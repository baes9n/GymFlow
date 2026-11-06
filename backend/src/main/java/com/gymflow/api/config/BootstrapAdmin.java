package com.gymflow.api.config;

import com.gymflow.api.model.Usuario;
import com.gymflow.api.model.enums.RolUsuario;
import com.gymflow.api.model.enums.EstadoUsuario;
import com.gymflow.api.repository.UsuarioRepository;
import java.util.Locale;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class BootstrapAdmin {
    private static final Logger log = LoggerFactory.getLogger(BootstrapAdmin.class);

    @Bean
    ApplicationRunner crearAdministradorInicial(UsuarioRepository usuarios, PasswordEncoder encoder,
            @Value("${gymflow.bootstrap.email:}") String email,
            @Value("${gymflow.bootstrap.password:}") String password) {
        return args -> {
            if (usuarios.existsByRol(RolUsuario.ADMIN)) return;
            if (email.isBlank() && password.isBlank()) {
                log.warn("No existe ADMIN. Define BOOTSTRAP_ADMIN_EMAIL y BOOTSTRAP_ADMIN_PASSWORD.");
                return;
            }
            if (email.isBlank() || password.isBlank()) {
                throw new IllegalStateException("Debes definir las dos variables BOOTSTRAP_ADMIN_EMAIL y BOOTSTRAP_ADMIN_PASSWORD");
            }
            if (password.length() < 12 || password.length() > 64 || !email.contains("@")) {
                throw new IllegalStateException("Correo invalido o contrasena admin fuera del rango 12-64");
            }
            String correo = email.strip().toLowerCase(Locale.ROOT);
            if (usuarios.existsByCorreoIgnoreCase(correo)) {
                throw new IllegalStateException("El correo del primer administrador ya esta ocupado");
            }
            Usuario admin = new Usuario();
            admin.setNombre("Administrador");
            admin.setApellido("GymFlow");
            admin.setCorreo(correo);
            admin.setRol(RolUsuario.ADMIN);
            admin.setEstado(EstadoUsuario.ACTIVO);
            admin.setPasswordHash(encoder.encode(password));
            usuarios.saveAndFlush(admin);
            log.info("Cuenta ADMIN inicial creada: {} (no se imprime la contrasena)", correo);
        };
    }
}
