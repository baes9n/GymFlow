package com.gymflow.api.dto;
import java.math.BigDecimal;
import com.gymflow.api.model.Plan;
import com.gymflow.api.model.enums.NivelMembresia;
import com.gymflow.api.exception.ApiException;
import org.springframework.http.HttpStatus;
import java.math.RoundingMode;

public record CotizacionMembresia(Long planId, NivelMembresia nivel, Integer meses,
    Integer dias, BigDecimal precioBaseUsd, Integer descuentoPorcentaje, BigDecimal totalUsd) {
    public static CotizacionMembresia calcular(Plan plan, Integer mesesSolicitados) {
        int meses = mesesSolicitados == null ? 1 : mesesSolicitados;
        if (plan.getNivel() == NivelMembresia.LEGACY) {
            if (meses != 1) throw new ApiException(HttpStatus.BAD_REQUEST, "El plan anterior solo admite su duración original");
            return new CotizacionMembresia(plan.getId(), plan.getNivel(), 1, plan.getDuracionDias(), plan.getPrecioUsd(), 0, plan.getPrecioUsd());
        }
        if (meses != 1 && meses != 3 && meses != 12)
            throw new ApiException(HttpStatus.BAD_REQUEST, "Selecciona 1, 3 o 12 meses");
        int descuento = meses == 3 ? 5 : meses == 12 ? 15 : 0;
        BigDecimal bruto = plan.getPrecioUsd().multiply(BigDecimal.valueOf(meses));
        BigDecimal total = bruto.multiply(BigDecimal.valueOf(100-descuento))
            .divide(BigDecimal.valueOf(100), 2, RoundingMode.HALF_UP);
        return new CotizacionMembresia(plan.getId(), plan.getNivel(), meses,
            meses*30, plan.getPrecioUsd(), descuento, total);
    }
}
