package com.gymflow.api.service;

import com.gymflow.api.exception.ApiException;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.regex.Pattern;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

/**
 * Envío de correo mediante Gmail API: OAuth2 (refresh token) + HTTPS.
 * No usa SMTP, contraseñas de aplicación, Apps Script ni un dominio propio.
 * El servidor es el ÚNICO lugar que lee las credenciales privadas.
 */
@Service
public class CorreoApiService {
    private static final URI OAUTH_TOKEN_URI = URI.create("https://oauth2.googleapis.com/token");
    private static final URI GMAIL_SEND_URI = URI.create("https://gmail.googleapis.com/gmail/v1/users/me/messages/send");
    private static final Pattern EMAIL = Pattern.compile(
            "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9.-]*[A-Za-z0-9])?$");

    private final HttpClient http;
    private final JsonMapper mapper;
    private final String remitente;
    private final Path credenciales;
    private final Path tokenFile;
    private final String publicUrl;
    private final URI tokenEndpoint;
    private final URI sendEndpoint;
    private volatile String accessToken;
    private volatile Instant accessTokenExpires = Instant.EPOCH;

    @Autowired
    public CorreoApiService(
            JsonMapper mapper,
            @Value("${gymflow.email.gmail.from:}") String remitente,
            @Value("${gymflow.email.gmail.credentials-path:~/.config/gymflow/gmail/credentials.json}") String credentialsPath,
            @Value("${gymflow.email.gmail.token-path:~/.config/gymflow/gmail/token.json}") String tokenPath,
            @Value("${gymflow.public-url:http://localhost:4200}") String publicUrl) {
        this(HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(6)).build(),
                mapper, remitente, resolverRuta(credentialsPath), resolverRuta(tokenPath),
                publicUrl, OAUTH_TOKEN_URI, GMAIL_SEND_URI);
    }

    // Constructor inyectable para pruebas locales, sin conectar con Google.
    CorreoApiService(HttpClient http, JsonMapper mapper, String remitente, Path credenciales,
                     Path tokenFile, String publicUrl, URI tokenEndpoint, URI sendEndpoint) {
        this.http = http;
        this.mapper = mapper;
        this.remitente = remitente == null ? "" : remitente.strip();
        this.credenciales = credenciales;
        this.tokenFile = tokenFile;
        this.publicUrl = publicUrl == null ? "" : publicUrl.strip();
        this.tokenEndpoint = tokenEndpoint;
        this.sendEndpoint = sendEndpoint;
    }

    private static Path resolverRuta(String ruta) {
        String home = System.getProperty("user.home");
        if (ruta == null || ruta.isBlank()) return Path.of(home, ".config", "gymflow", "gmail", "invalid");
        if (ruta.equals("~")) return Path.of(home);
        if (ruta.startsWith("~/")) return Path.of(home, ruta.substring(2));
        return Path.of(ruta);
    }

    public boolean configurado() {
        return correoValido(remitente) && Files.isRegularFile(credenciales)
                && Files.isReadable(credenciales) && Files.isRegularFile(tokenFile)
                && Files.isReadable(tokenFile);
    }

    private static boolean correoValido(String correo) {
        return correo != null && correo.length() <= 254 && EMAIL.matcher(correo).matches();
    }

    public String urlPublica(String ruta, String token) {
        return publicUrl.replaceAll("/+$", "") + ruta + "?token=" + token;
    }

    public void enviarVerificacion(String destino, String nombre, String url) {
        String saludo = nombre == null || nombre.isBlank() ? "Hola" : "Hola, " + nombre.strip();
        String asunto = "GymFlow | Verifica tu correo";
        String cuerpoPlano = saludo + ".\n\nBienvenido a GymFlow. Confirma tu correo para activar tu cuenta.\n"
                + "El enlace estará disponible durante 24 horas.\n\n" + url
                + "\n\nSi no solicitaste el registro, ignora este mensaje.\nGymFlow";
        String cuerpoHtml = htmlMensaje("Verifica tu correo", saludo, "Activa tu cuenta para comenzar a usar GymFlow.",
                "Verificar mi correo", url, "El enlace caduca en 24 horas.");
        enviar(destino, asunto, cuerpoPlano, cuerpoHtml);
    }

    public void enviarCambio(String destino, String url) {
        String asunto = "GymFlow | Confirma tu nuevo correo";
        String cuerpoPlano = "Hola.\n\nSolicitaste actualizar tu correo en GymFlow. "
                + "Confirma la nueva dirección con este enlace (caduca en 20 minutos):\n\n"
                + url + "\n\nSi no solicitaste el cambio, no abras el enlace.\nGymFlow";
        String cuerpoHtml = htmlMensaje("Confirma tu nuevo correo", "Hola",
                "Solicitaste cambiar la dirección de correo de tu cuenta GymFlow.",
                "Confirmar nuevo correo", url, "El enlace caduca en 20 minutos.");
        enviar(destino, asunto, cuerpoPlano, cuerpoHtml);
    }

    /** Usa el mismo canal HTTPS/OAuth que la verificación de correo. */
    public void enviarRecuperacion(String destino, String nombre, String url) {
        String saludo = nombre == null || nombre.isBlank() ? "Hola" : "Hola, " + nombre.strip();
        String asunto = "GymFlow | Restablece tu contraseña";
        String cuerpoPlano = saludo + ".\n\nRecibimos una solicitud para cambiar la contraseña de tu cuenta GymFlow."
                + "\nEl enlace caduca en 30 minutos y solo puede utilizarse una vez.\n\n"
                + url + "\n\nSi no solicitaste este cambio, ignora el mensaje."
                + " Tu contraseña actual seguirá funcionando.\nGymFlow";
        String cuerpoHtml = htmlMensaje("Restablece tu contraseña", saludo,
                "Recibimos una solicitud para crear una contraseña nueva para tu cuenta GymFlow.",
                "Crear nueva contraseña", url,
                "Por seguridad, el enlace caduca en 30 minutos y es de un solo uso.");
        enviar(destino, asunto, cuerpoPlano, cuerpoHtml);
    }

    /** Correo de notificación generado con datos controlados por el servidor. */
    public void enviarNotificacion(String destino,String titulo,String detalle,String ruta) {
        if(ruta==null || !ruta.startsWith("/sistema/")) throw new IllegalArgumentException("Ruta inválida");
        String enlace=publicUrl.replaceAll("/+$", "")+ruta;
        String html=htmlMensaje(titulo,"Hola",detalle,"Ver en GymFlow",enlace,
                "Puedes ajustar los correos informativos en tu centro de notificaciones.");
        String texto="GymFlow\n\n"+titulo+"\n\n"+detalle+"\n\n"+enlace
                +"\n\nConfigura tus preferencias dentro de GymFlow.";
        enviar(destino,"GymFlow | "+titulo,texto,html);
    }

    /** Comprobante informativo, no factura electrónica del SRI; un archivo por pago aprobado. */
    public void enviarComprobante(String destino,String titulo,String detalle,String ruta,String referencia,byte[] pdf) {
        if (ruta==null || !ruta.startsWith("/sistema/")) throw new IllegalArgumentException("Ruta inválida");
        if (pdf==null || pdf.length<100 || pdf.length>1_000_000) throw new IllegalArgumentException("PDF inválido");
        String enlace=publicUrl.replaceAll("/+$", "")+ruta;
        String aviso="Adjuntamos tu comprobante interno de pago en PDF. NO es factura electrónica autorizada por el SRI.";
        String plano="GymFlow | "+titulo+"\n\n"+detalle+"\n\n"+aviso+"\n\nConsulta: "+enlace;
        String html=htmlMensaje("Tu comprobante de pago", "Hola", detalle+" "+aviso,
            "Consultar mi pago", enlace, "Documento de carácter informativo.");
        String nombre="GymFlow-Comprobante-"+(referencia==null?"pago":referencia.replaceAll("[^A-Za-z0-9_-]",""))+".pdf";
        enviarRaw(destino,"GymFlow | Comprobante de pago",mimePdf(remitente,destino,"GymFlow | Comprobante de pago",plano,html,nombre,pdf));
    }

    static String mimePdf(String origen,String destino,String asunto,String texto,String html,String nombre,byte[] pdf) {
        String boundary="gf_related_"+java.util.UUID.randomUUID().toString().replace("-","");
        String inner="gf_alternative_"+java.util.UUID.randomUUID().toString().replace("-","");
        String encAsunto="=?UTF-8?B?"+Base64.getEncoder().encodeToString(asunto.getBytes(StandardCharsets.UTF_8))+"?=";
        StringBuilder sb=new StringBuilder("From: GymFlow <"+origen+">\r\nTo: "+destino+"\r\nSubject: "+encAsunto+
          "\r\nMIME-Version: 1.0\r\nContent-Type: multipart/mixed; boundary=\""+boundary+"\"\r\n\r\n"+
          "--"+boundary+"\r\nContent-Type: multipart/alternative; boundary=\""+inner+"\"\r\n\r\n");
        for (String[] part:new String[][]{{"text/plain",texto},{"text/html",html}}) {
            sb.append("--").append(inner).append("\r\nContent-Type: ").append(part[0]).append("; charset=UTF-8\r\n")
              .append("Content-Transfer-Encoding: base64\r\n\r\n")
              .append(Base64.getMimeEncoder(76,"\r\n".getBytes(StandardCharsets.US_ASCII))
                .encodeToString(part[1].getBytes(StandardCharsets.UTF_8))).append("\r\n");
        }
        sb.append("--").append(inner).append("--\r\n--").append(boundary)
          .append("\r\nContent-Type: application/pdf; name=\"").append(nombre).append("\"\r\n")
          .append("Content-Disposition: attachment; filename=\"").append(nombre).append("\"\r\n")
          .append("Content-Transfer-Encoding: base64\r\n\r\n")
          .append(Base64.getMimeEncoder(76,"\r\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(pdf))
          .append("\r\n--").append(boundary).append("--\r\n");
        return sb.toString();
    }

    private static String htmlMensaje(String titulo, String saludo, String descripcion,
                                      String boton, String url, String aviso) {
        return "<!doctype html><html lang=\"es\"><head><meta charset=\"UTF-8\"></head>"
                + "<body style=\"margin:0;padding:32px 14px;background:#f3f5f8;font-family:Arial,sans-serif;color:#152239\">"
                + "<div style=\"max-width:540px;margin:0 auto;background:white;border-radius:18px;padding:36px\">"
                + "<div style=\"font-weight:800;font-size:26px;color:#147f74\">GymFlow.</div>"
                + "<h1 style=\"font-size:25px;margin:28px 0 18px\">" + escaparHtml(titulo) + "</h1>"
                + "<p style=\"font-size:16px;line-height:1.7\">" + escaparHtml(saludo) + ".</p>"
                + "<p style=\"font-size:16px;line-height:1.7\">" + escaparHtml(descripcion) + "</p>"
                + "<p style=\"margin:32px 0\"><a href=\"" + escaparHtml(url) + "\""
                + " style=\"background:#147f74;color:white;padding:15px 24px;text-decoration:none;border-radius:10px;"
                + "font-weight:700;display:inline-block\">" + escaparHtml(boton) + "</a></p>"
                + "<p style=\"font-size:13px;color:#526074;line-height:1.6\">" + escaparHtml(aviso)
                + " Si no realizaste esta solicitud, puedes ignorar este mensaje.</p>"
                + "</div></body></html>";
    }

    static String escaparHtml(String valor) {
        if (valor == null) return "";
        return valor.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private void enviar(String destino, String asunto, String texto, String html) {
        if (!configurado()) {
            throw fallo("Gmail API no está configurada. Revisa GYMFLOW_GMAIL_FROM y los archivos OAuth.");
        }
        if (!correoValido(destino)) throw fallo("La dirección destinataria no es válida.");
        try {
            enviarRaw(destino,asunto,mime(remitente, destino, asunto, texto, html));
        } catch (ApiException ex) { throw ex; }
    }

    private void enviarRaw(String destino,String asunto,String mimeTexto) {
        if (!configurado()) throw fallo("Gmail API no está configurada.");
        if (!correoValido(destino)) throw fallo("La dirección destinataria no es válida.");
        try {
            String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(mimeTexto.getBytes(StandardCharsets.UTF_8));
            HttpRequest req = HttpRequest.newBuilder(sendEndpoint)
                    .timeout(Duration.ofSeconds(25))
                    .header("Authorization", "Bearer " + obtenerAccessToken())
                    .header("Content-Type", "application/json; charset=utf-8")
                    .POST(HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(Map.of("raw", raw))))
                    .build();
            HttpResponse<String> response = http.send(req,
                    HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
            if (response.statusCode() != 200 ||
                    mapper.readTree(response.body()).path("id").asText("").isBlank()) {
                // Nunca se revela la respuesta de Google: puede contener información sensible.
                throw fallo("Gmail API no confirmó el envío. Comprueba los permisos y el estado OAuth.");
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw fallo("Se interrumpió la comunicación con Gmail API.");
        } catch (IOException | IllegalArgumentException | tools.jackson.core.JacksonException e) {
            throw fallo("No fue posible conectar con Gmail API. Puedes solicitar otro enlace.");
        }
    }

    /** Se renueva sin intervención del usuario y se reutiliza hasta cerca de su caducidad. */
    private synchronized String obtenerAccessToken() throws IOException, InterruptedException {
        if (accessToken != null && Instant.now().isBefore(accessTokenExpires)) return accessToken;
        JsonNode client = mapper.readTree(Files.readString(credenciales)).path("installed");
        JsonNode almacen = mapper.readTree(Files.readString(tokenFile));
        String clientId = client.path("client_id").asText("");
        String clientSecret = client.path("client_secret").asText("");
        String refresh = almacen.path("refresh_token").asText("");
        if (clientId.isBlank() || clientSecret.isBlank() || refresh.isBlank()) {
            throw fallo("Faltan credenciales OAuth. Autoriza nuevamente la cuenta de GymFlow.");
        }
        String form = "grant_type=refresh_token&client_id=" + codificar(clientId)
                + "&client_secret=" + codificar(clientSecret)
                + "&refresh_token=" + codificar(refresh);
        HttpRequest req = HttpRequest.newBuilder(tokenEndpoint)
                .timeout(Duration.ofSeconds(18))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(form, StandardCharsets.UTF_8))
                .build();
        HttpResponse<String> response = http.send(req,
                HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        if (response.statusCode() != 200) {
            throw fallo("Google rechazó la autorización OAuth. Comprueba si caducó el refresh token.");
        }
        JsonNode result = mapper.readTree(response.body());
        String nuevo = result.path("access_token").asText("");
        if (nuevo.isBlank()) throw fallo("Google no entregó un access token válido.");
        long duracion = Math.max(30, result.path("expires_in").asLong(3600) - 90);
        this.accessToken = nuevo;
        this.accessTokenExpires = Instant.now().plusSeconds(duracion);
        return nuevo;
    }

    private static String codificar(String valor) {
        return URLEncoder.encode(valor, StandardCharsets.UTF_8);
    }

    static String mime(String origen, String destino, String asunto, String texto, String html) {
        if (!correoValido(origen) || !correoValido(destino)) throw new IllegalArgumentException("Correo inválido");
        String frontera = "gymflow_" + java.util.UUID.randomUUID().toString().replace("-", "");
        String encodedSubject = "=?UTF-8?B?" + Base64.getEncoder().encodeToString(asunto.getBytes(StandardCharsets.UTF_8)) + "?=";
        return "From: GymFlow <" + origen + ">\r\n"
                + "To: " + destino + "\r\n"
                + "Subject: " + encodedSubject + "\r\n"
                + "MIME-Version: 1.0\r\n"
                + "Content-Type: multipart/alternative; boundary=\"" + frontera + "\"\r\n\r\n"
                + "--" + frontera + "\r\nContent-Type: text/plain; charset=UTF-8\r\n"
                + "Content-Transfer-Encoding: base64\r\n\r\n"
                + Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(texto.getBytes(StandardCharsets.UTF_8)) + "\r\n"
                + "--" + frontera + "\r\nContent-Type: text/html; charset=UTF-8\r\n"
                + "Content-Transfer-Encoding: base64\r\n\r\n"
                + Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII))
                        .encodeToString(html.getBytes(StandardCharsets.UTF_8)) + "\r\n"
                + "--" + frontera + "--\r\n";
    }

    private static ApiException fallo(String mensaje) {
        return new ApiException(HttpStatus.SERVICE_UNAVAILABLE, mensaje);
    }
}
