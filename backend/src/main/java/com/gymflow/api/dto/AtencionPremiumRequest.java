package com.gymflow.api.dto;
import jakarta.validation.constraints.Size;
import java.time.OffsetDateTime;
public record AtencionPremiumRequest(OffsetDateTime fecha, @Size(max=1200) String notas) {}
