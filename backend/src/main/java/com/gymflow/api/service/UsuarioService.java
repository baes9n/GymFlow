package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.Usuario;
import com.gymflow.api.model.enums.EstadoUsuario;
import com.gymflow.api.model.enums.RolUsuario;
import com.gymflow.api.repository.UsuarioRepository;
import java.util.List;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UsuarioService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    public UsuarioService(UsuarioRepository usuarios, PasswordEncoder encoder) {
        this.usuarios = usuarios; this.encoder = encoder;
    }

    @Transactional
    public UsuarioResponse crearDesdeAdmin(CrearUsuarioRequest request) {
        if (request.rol() == RolUsuario.ADMIN) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "No se crean administradores con este endpoint");
        }
        return crear(request.nombre(), request.apellido(), request.correo(),
                request.password(), request.telefono(), request.rol(), request.tipoDocumento(),
                request.numeroDocumento(), request.provincia(), request.ciudad(), request.direccion(), request.fechaNacimiento(), true);
    }

    // Registro publico: SIEMPRE crea CLIENTE. Nunca se acepta un rol desde el navegador.
    @Transactional
    public UsuarioResponse registrarCliente(RegistroClienteRequest request) {
        return crear(request.nombre(), request.apellido(), request.correo(),
                request.password(), null, RolUsuario.CLIENTE, null,
                null, null, null, null, request.fechaNacimiento(), false);
    }

    private UsuarioResponse crear(String nombre, String apellido, String correo,
            String password, String telefono, RolUsuario rol, String tipoDocumento,
            String numeroDocumento, String provincia, String ciudad, String direccion, LocalDate fechaNacimiento, boolean verificado) {
        validarEdad(fechaNacimiento, rol == RolUsuario.CLIENTE);
        String normalized = correo.strip().toLowerCase(Locale.ROOT);
        if (usuarios.existsByCorreoIgnoreCase(normalized)) {
            throw new ApiException(HttpStatus.CONFLICT, "El correo ya esta registrado");
        }
        Usuario nuevo = new Usuario();
        nuevo.setNombre(nombre.strip());
        nuevo.setApellido(apellido.strip());
        nuevo.setCorreo(normalized);
        nuevo.setPasswordHash(encoder.encode(password));
        nuevo.setRol(rol);
        nuevo.setEstado(EstadoUsuario.ACTIVO);
        nuevo.setCorreoVerificado(verificado);
        nuevo.setFechaNacimiento(fechaNacimiento);
        nuevo.setTelefono(telefono == null || telefono.isBlank() ? null : telefono.strip());
        aplicarDatos(nuevo, tipoDocumento, numeroDocumento, provincia, ciudad, direccion, telefono);
        return UsuarioResponse.de(usuarios.saveAndFlush(nuevo));
    }

    @Transactional
    public UsuarioResponse actualizarMiPerfil(Long id, ActualizarPerfilRequest r) {
        Usuario u=usuarios.findById(id).filter(Usuario::isActivo).orElseThrow(()->
            new ApiException(HttpStatus.NOT_FOUND,"Cuenta no encontrada"));
        u.setNombre(r.nombre().strip());u.setApellido(r.apellido().strip());
        if (r.fechaNacimiento() != null) {
            validarEdad(r.fechaNacimiento(), u.getRol() == RolUsuario.CLIENTE);
            u.setFechaNacimiento(r.fechaNacimiento());
        }
        aplicarDatos(u,r.tipoDocumento(),r.numeroDocumento(),r.provincia(),r.ciudad(),r.direccion(),r.telefono());
        return UsuarioResponse.de(usuarios.saveAndFlush(u));
    }

    @Transactional(readOnly = true)
    public List<UsuarioResponse> listar() {
        return usuarios.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(UsuarioResponse::de).toList();
    }

    @Transactional
    public UsuarioResponse cambiarEstado(Long id, EstadoUsuario estado, Long idAdmin) {
        Usuario usuario = usuarios.findById(id).orElseThrow(() ->
                new ApiException(HttpStatus.NOT_FOUND, "Usuario no encontrado"));
        if (usuario.getId().equals(idAdmin) && estado == EstadoUsuario.INACTIVO) {
            throw new ApiException(HttpStatus.CONFLICT, "No puedes desactivar tu propia cuenta");
        }
        if (usuario.getRol() == RolUsuario.ADMIN && estado == EstadoUsuario.INACTIVO) {
            throw new ApiException(HttpStatus.CONFLICT, "No se permite desactivar administradores desde esta operacion");
        }
        usuario.setEstado(estado);
        return UsuarioResponse.de(usuarios.saveAndFlush(usuario));
    }
    @Transactional
    public UsuarioResponse actualizarDatos(Long id, DatosFacturacionRequest req) {
        Usuario u=usuarios.findById(id).orElseThrow(()->new ApiException(HttpStatus.NOT_FOUND,"Usuario no encontrado"));
        if(u.getRol()!=RolUsuario.CLIENTE) throw new ApiException(HttpStatus.BAD_REQUEST,"Solo clientes tienen ficha de facturacion");
        aplicarDatos(u,req.tipoDocumento(),req.numeroDocumento(),req.provincia(),req.ciudad(),req.direccion(),req.telefono());
        return UsuarioResponse.de(usuarios.saveAndFlush(u));
    }
    /**
     * GymFlow permite registros autonomos de adultos. Hasta que exista un flujo
     * de consentimiento de representantes, los menores no pueden registrarse.
     * La validacion se realiza aqui ademas del formulario web, para cubrir la API.
     */
    private static void validarEdad(LocalDate nacimiento, boolean obligatorio) {
        if (nacimiento == null) {
            if (obligatorio) {
                throw new ApiException(HttpStatus.BAD_REQUEST, "La fecha de nacimiento es obligatoria para clientes");
            }
            return;
        }
        LocalDate hoy = LocalDate.now(ZoneId.of("America/Guayaquil"));
        if (!esMayorDeEdad(nacimiento, hoy)) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                "Debes tener al menos 18 anos para registrarte en GymFlow");
        }
    }

    static boolean esMayorDeEdad(LocalDate nacimiento, LocalDate hoy) {
        return nacimiento != null && !nacimiento.isAfter(hoy.minusYears(18));
    }

    private static String txt(String v){return v==null||v.isBlank()?null:v.strip();}
    private static void aplicarDatos(Usuario u,String tipo,String numero,String provincia,String ciudad,String direccion,String telefono){
        String doc=txt(numero); String t=txt(tipo);
        if(doc!=null && t==null) throw new ApiException(HttpStatus.BAD_REQUEST,"Selecciona el tipo de documento");
        if(doc==null && t!=null) throw new ApiException(HttpStatus.BAD_REQUEST,"Ingresa el numero de documento");
        if(doc!=null){
            if("CEDULA".equals(t) && !doc.matches("[0-9]{10}")) throw new ApiException(HttpStatus.BAD_REQUEST,"Cedula debe tener 10 digitos");
            if("RUC".equals(t) && !doc.matches("[0-9]{13}")) throw new ApiException(HttpStatus.BAD_REQUEST,"RUC debe tener 13 digitos");
            if("PASAPORTE".equals(t) && !doc.matches("[A-Za-z0-9-]{5,20}")) throw new ApiException(HttpStatus.BAD_REQUEST,"Pasaporte no valido");
            if(!java.util.Set.of("CEDULA","RUC","PASAPORTE").contains(t)) throw new ApiException(HttpStatus.BAD_REQUEST,"Tipo de documento invalido");
        }
        u.setTipoDocumento(t);u.setNumeroDocumento(doc);u.setProvincia(txt(provincia));
        u.setCiudad(txt(ciudad));u.setDireccion(txt(direccion));u.setTelefono(txt(telefono));
    }
}
