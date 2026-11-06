package com.gymflow.api.dto;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

// Constancia de la simulacion: no equivale a factura ni comprobante tributario.
public record ComprobanteDemoResponse(String tipo, String leyenda, String referencia,
        Long pagoId, Long clienteId, Long planId, String planNombre,
        BigDecimal importeUsd, String moneda, String resultado, OffsetDateTime procesadoEn,
        String metodoPago, String tarjetaUltimos4, Long cajeroId,
        BigDecimal recibidoUsd, BigDecimal cambioUsd,
        String compradorNombre, String compradorDocumento, String compradorDireccion, String compradorCiudad,
        String emisorNombre, String emisorRazonSocial, String emisorRuc, String emisorDireccion,
        String emisorCiudad, String emisorTelefono, String emisorCorreo,
        String concepto, boolean datosHistoricos, String cajeroNombre) {}
