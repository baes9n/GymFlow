package com.gymflow.api.dto;
public record LoginResponse(String accessToken, String tokenType, long expiresIn, UsuarioResponse usuario) {}
