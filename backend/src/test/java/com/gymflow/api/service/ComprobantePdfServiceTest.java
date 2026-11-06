package com.gymflow.api.service;

import com.gymflow.api.dto.ComprobanteDemoResponse;
import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class ComprobantePdfServiceTest {
  private ComprobanteDemoResponse ejemplo(String estado) {
    return new ComprobanteDemoResponse("CONSTANCIA_GYMFLOW","PAGO DE PRUEBA", "GF-DEMO123", 2L,3L,4L,"Premium",
      new BigDecimal("29.50"),"USD",estado,OffsetDateTime.parse("2026-10-28T08:00:00-05:00"),
      "TARJETA_PRUEBA","4242",null,null,null,"Cliente Demo","0102030405","Calle 10","Cuenca",
      "GymFlow","GymFlow","0123456789001","Calle 1","Cuenca",null,null,"Membresía Premium",true,null);
  }
  @Test void comprobantePdfLegibleYNoFiscal(){
    byte[] pdf=new ComprobantePdfService().crear(ejemplo("APROBADO"));
    String raw=new String(pdf,StandardCharsets.ISO_8859_1);
    assertTrue(raw.startsWith("%PDF-1.4"));
    assertTrue(raw.contains("GF-DEMO123"));
    assertTrue(raw.contains("No constituye factura tributaria"));
  }
  @Test void rechazadoNoEmiteRecibo(){
    assertThrows(IllegalArgumentException.class,()->new ComprobantePdfService().crear(ejemplo("RECHAZADO")));
  }
  @Test void gmailIncluyePdfAdjuntoYAlternativas(){
    String mime=CorreoApiService.mimePdf("remitente@gmail.com","cliente@example.org","Comprobante", "Texto", "<p>HTML</p>",
      "GymFlow-Comprobante-GF-DEMO123.pdf",new byte[]{37,80,68,70,45,49,46,52});
    assertTrue(mime.contains("multipart/mixed"));
    assertTrue(mime.contains("multipart/alternative"));
    assertTrue(mime.contains("application/pdf"));
    assertTrue(mime.contains("Content-Disposition: attachment"));
  }
}
