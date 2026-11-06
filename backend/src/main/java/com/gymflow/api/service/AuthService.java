package com.gymflow.api.service;

import com.gymflow.api.dto.*;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.Usuario;
import com.gymflow.api.repository.UsuarioRepository;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder encoder;
    private final JwtService jwt;
    public AuthService(UsuarioRepository usuarios, PasswordEncoder encoder, JwtService jwt) {
        this.usuarios = usuarios; this.encoder = encoder; this.jwt = jwt;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest entrada) {
        String email = entrada.correo().strip().toLowerCase(Locale.ROOT);
        Usuario user = usuarios.findByCorreoIgnoreCase(email)
                .orElseThrow(() -> new ApiException(HttpStatus.UNAUTHORIZED, "Credenciales invalidas"));
        if (!user.isActivo() || !encoder.matches(entrada.password(), user.getPasswordHash())) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "Credenciales invalidas");
        }
        if (!user.isCorreoVerificado()) {
            throw new ApiException(HttpStatus.FORBIDDEN,
                    "Debes verificar tu correo electrónico antes de iniciar sesión");
        }
        return new LoginResponse(jwt.emitir(user), "Bearer", jwt.expiresIn(), UsuarioResponse.de(user));
    }

    @Transactional(readOnly = true)
    public UsuarioResponse me(Long id) {
        Usuario user = usuarios.findById(id).filter(Usuario::isActivo).orElseThrow(() ->
                new ApiException(HttpStatus.UNAUTHORIZED, "Usuario no disponible"));
        return UsuarioResponse.de(user);
    }
}
