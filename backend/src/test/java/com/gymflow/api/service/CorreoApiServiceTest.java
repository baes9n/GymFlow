package com.gymflow.api.service;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import tools.jackson.databind.json.JsonMapper;

import static org.junit.jupiter.api.Assertions.*;

/** Pruebas locales: NO conectan con Gmail ni contienen secretos reales. */
class CorreoApiServiceTest {
    private final JsonMapper mapper = JsonMapper.builder().build();
    @TempDir Path temp;

    @Test void noSeConsideraConfiguradoSinCredenciales() {
        var s = crear("gymflow@gmail.com", temp.resolve("no.json"), temp.resolve("no-token.json"));
        assertFalse(s.configurado());
    }

    @Test void soloSeConfiguraConRemitenteValidoYAmbosArchivos() throws Exception {
        var creds = temp.resolve("credentials.json");
        var token = temp.resolve("token.json");
        Files.writeString(creds, "{\"installed\":{}}");
        Files.writeString(token, "{}");
        assertTrue(crear("gymflow@gmail.com", creds, token).configurado());
        assertFalse(crear("gymflow@gmail.com\r\nBcc:other@example.org", creds, token).configurado());
        assertFalse(crear("", creds, token).configurado());
    }

    @Test void urlConservaRutasAngularSinDuplicarBarras() {
        var s = crear("", temp.resolve("a"), temp.resolve("b"));
        assertEquals("http://localhost:4200/verificar-cuenta?token=abc", s.urlPublica("/verificar-cuenta", "abc"));
        assertEquals("http://localhost:4200/confirmar-correo?token=abc", s.urlPublica("/confirmar-correo", "abc"));
    }

    @Test void htmlEscapaDatosIngresadosPorElUsuario() {
        assertEquals("Ana &lt;script&gt;&amp;", CorreoApiService.escaparHtml("Ana <script>&"));
        assertEquals("&quot;&#39;", CorreoApiService.escaparHtml("\"'"));
    }

    @Test void mimeContieneTextoYHtmlConUnicode() {
        String mensaje = CorreoApiService.mime("emisor@gmail.com", "destino@example.org",
                "GymFlow | Verificación", "Hola!", "<h1>¡Hola!</h1>");
        assertTrue(mensaje.contains("From: GymFlow <emisor@gmail.com>\r\n"));
        assertTrue(mensaje.contains("To: destino@example.org\r\n"));
        assertTrue(mensaje.contains("Content-Type: multipart/alternative"));
        assertTrue(mensaje.contains("Content-Type: text/html; charset=UTF-8"));
        assertTrue(mensaje.contains("=?UTF-8?B?"));
        assertFalse(mensaje.contains("\nBcc:"));
        assertThrows(IllegalArgumentException.class, () -> CorreoApiService.mime(
                "emisor@gmail.com", "destino@example.org\r\nBcc:other@evil.test", "hola", "a", "b"));
    }

    @Test void renuevaOAuthYCreaCorreoSinUsarSmtp() throws Exception {
        Path credentials = temp.resolve("credentials.json");
        Path token = temp.resolve("token.json");
        Files.writeString(credentials, "{\"installed\":{\"client_id\":\"test-client\",\"client_secret\":\"test-secret\"}}");
        Files.writeString(token, "{\"refresh_token\":\"test-refresh\"}");
        AtomicInteger renovaciones = new AtomicInteger();
        AtomicInteger envios = new AtomicInteger();
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/token", req -> {
            renovaciones.incrementAndGet();
            String request = new String(req.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(request.contains("grant_type=refresh_token"));
            assertTrue(request.contains("refresh_token=test-refresh"));
            byte[] resp = "{\"access_token\":\"test-access\",\"expires_in\":3600}".getBytes(StandardCharsets.UTF_8);
            req.getResponseHeaders().set("Content-Type", "application/json");
            req.sendResponseHeaders(200, resp.length);
            try (var body = req.getResponseBody()) { body.write(resp); }
        });
        server.createContext("/send", req -> {
            envios.incrementAndGet();
            assertEquals("Bearer test-access", req.getRequestHeaders().getFirst("Authorization"));
            String json = new String(req.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String raw = mapper.readTree(json).path("raw").asText("");
            String mime = new String(Base64.getUrlDecoder().decode(raw), StandardCharsets.UTF_8);
            assertTrue(mime.contains("To: destino@example.org"));
            assertTrue(mime.contains("multipart/alternative"));
            byte[] resp = "{\"id\":\"test-message-id\"}".getBytes(StandardCharsets.UTF_8);
            req.getResponseHeaders().set("Content-Type", "application/json");
            req.sendResponseHeaders(200, resp.length);
            try (var body = req.getResponseBody()) { body.write(resp); }
        });
        server.start();
        try {
            URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
            var servicio = new CorreoApiService(HttpClient.newHttpClient(), mapper,
                    "emisor@gmail.com", credentials, token, "http://localhost:4200/",
                    base.resolve("/token"), base.resolve("/send"));
            servicio.enviarVerificacion("destino@example.org", "Ana", "http://localhost:4200/verificar-cuenta?token=abc");
            servicio.enviarCambio("destino@example.org", "http://localhost:4200/confirmar-correo?token=xyz");
            servicio.enviarRecuperacion("destino@example.org", "Ana", "http://localhost:4200/restablecer-contrasena?token=abc");
            assertEquals(1, renovaciones.get(), "Debe reutilizar el access token");
            assertEquals(3, envios.get());
        } finally {
            server.stop(0);
        }
    }

    private CorreoApiService crear(String from, Path cred, Path token) {
        return new CorreoApiService(HttpClient.newHttpClient(), mapper, from, cred, token,
                "http://localhost:4200/", URI.create("http://127.0.0.1/token"), URI.create("http://127.0.0.1/send"));
    }
}
