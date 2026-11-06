package com.gymflow.api.model.enums;

/** LEGACY mantiene los planes anteriores; sus clientes conservan los beneficios PLUS. */
public enum NivelMembresia {
    BASIC, PLUS, PREMIUM, LEGACY;
    public boolean permiteEntrenador() { return this == PLUS || this == PREMIUM || this == LEGACY; }
    public boolean permitePremium() { return this == PREMIUM; }
    public int jerarquia() { return switch(this) {case BASIC -> 1; case PLUS, LEGACY -> 2; case PREMIUM -> 3;}; }
}
