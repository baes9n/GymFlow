package com.gymflow.api.service;

import com.gymflow.api.dto.LoginRequest;
import com.gymflow.api.exception.ApiException;
import com.gymflow.api.model.Usuario;
import com.gymflow.api.model.enums.EstadoUsuario;
import com.gymflow.api.model.enums.RolUsuario;
import com.gymflow.api.repository.UsuarioRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class VerificacionLoginTest {
 @Test void correoSinVerificarImpideLoginConPasswordCorrecta(){
  var users=mock(UsuarioRepository.class);var encoder=mock(PasswordEncoder.class);
  var jwt=mock(JwtService.class);var service=new AuthService(users,encoder,jwt);
  Usuario u=new Usuario();u.setNombre("Ana");u.setApellido("Prueba");
  u.setCorreo("ana@example.org");u.setPasswordHash("hash");
  u.setRol(RolUsuario.CLIENTE);u.setEstado(EstadoUsuario.ACTIVO);
  u.setCorreoVerificado(false);
  when(users.findByCorreoIgnoreCase("ana@example.org")).thenReturn(Optional.of(u));
  when(encoder.matches("password", "hash")).thenReturn(true);
  ApiException e=assertThrows(ApiException.class,()->service.login(new LoginRequest("ana@example.org","password")));
  assertEquals(HttpStatus.FORBIDDEN,e.getStatus());verifyNoInteractions(jwt);
 }
 @Test void noExponeEstadoVerificacionConPasswordIncorrecta(){
  var users=mock(UsuarioRepository.class);var encoder=mock(PasswordEncoder.class);
  var jwt=mock(JwtService.class);var service=new AuthService(users,encoder,jwt);
  Usuario u=new Usuario();u.setCorreo("ana@example.org");u.setPasswordHash("hash");
  u.setEstado(EstadoUsuario.ACTIVO);u.setCorreoVerificado(false);
  when(users.findByCorreoIgnoreCase("ana@example.org")).thenReturn(Optional.of(u));
  when(encoder.matches("incorrecta", "hash")).thenReturn(false);
  ApiException e=assertThrows(ApiException.class,()->service.login(new LoginRequest("ana@example.org","incorrecta")));
  assertEquals(HttpStatus.UNAUTHORIZED,e.getStatus());verifyNoInteractions(jwt);
 }
}
