package com.gymflow.api.config;

import com.gymflow.api.model.Usuario;
import com.gymflow.api.repository.UsuarioRepository;
import java.util.Arrays;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.server.resource.InvalidBearerTokenException;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
public class SecurityConfig {
    @Bean PasswordEncoder passwordEncoder() { return new BCryptPasswordEncoder(12); }

    @Bean
    SecurityFilterChain securityFilterChain(HttpSecurity http, UsuarioRepository usuarios) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                         .requestMatchers(HttpMethod.GET,"/api/public/avatar/**").permitAll()
                        .requestMatchers("/api/public/status", "/actuator/health", "/actuator/health/**").permitAll()
                         .requestMatchers(HttpMethod.POST,"/api/auth/correo/confirmar",
                           "/api/auth/verificacion/confirmar","/api/auth/verificacion/reenviar",
                           "/api/auth/password/solicitar","/api/auth/password/restablecer").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/login", "/api/auth/registro", "/api/acceso/registrar").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/public/planes", "/api/public/planes/**").permitAll()
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        .requestMatchers("/api/entrenador/**").hasRole("ENTRENADOR")
                        .requestMatchers("/api/cliente/**").hasRole("CLIENTE")
                        .requestMatchers("/api/perfil/**", "/api/notificaciones/**").authenticated()
                        .requestMatchers(HttpMethod.GET, "/api/auth/me").authenticated()
                        .anyRequest().denyAll())
                .oauth2ResourceServer(o -> o.jwt(jwt -> jwt
                        .jwtAuthenticationConverter(t -> autenticarUsuarioActivo(t, usuarios))))
                .httpBasic(AbstractHttpConfigurer::disable)
                .formLogin(AbstractHttpConfigurer::disable)
                .build();
    }

    // El rol y el estado se comprueban en PostgreSQL en cada peticion.
    private JwtAuthenticationToken autenticarUsuarioActivo(Jwt token, UsuarioRepository usuarios) {
        long id;
        try { id = Long.parseLong(token.getSubject()); }
        catch (RuntimeException ex) { throw new InvalidBearerTokenException("Identificador de token invalido"); }
        Usuario usuario = usuarios.findById(id).filter(Usuario::isActivo)
                .orElseThrow(() -> new InvalidBearerTokenException("Usuario inactivo o inexistente"));
        Object claimVersion = token.getClaim("cv");
        if(!usuario.isCorreoVerificado())
            throw new InvalidBearerTokenException("Correo electrónico pendiente de verificación");
        if(!(claimVersion instanceof Number cv) || cv.intValue()!=usuario.getCredencialVersion())
            throw new InvalidBearerTokenException("Sesión caducada. Inicia sesión nuevamente");
        return new JwtAuthenticationToken(token,
                List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name())),
                usuario.getCorreo());
    }

    @Bean CorsConfigurationSource corsConfigurationSource(
            @Value("${gymflow.cors.allowed-origins}") String origins) {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(origins.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Terminal-Key"));
        config.setMaxAge(3600L);
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
