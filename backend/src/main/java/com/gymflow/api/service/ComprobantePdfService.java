package com.gymflow.api.service;

import com.gymflow.api.dto.ComprobanteDemoResponse;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/** Crea un recibo interno legible y adjuntable, sin fingir autorización fiscal. */
@Service
public class ComprobantePdfService {
    private static final java.nio.charset.Charset PDF_TEXT = StandardCharsets.ISO_8859_1;
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public byte[] crear(ComprobanteDemoResponse c) {
        if(c==null || !"APROBADO".equals(c.resultado()))
            throw new IllegalArgumentException("Solo se emiten comprobantes de pagos aprobados");
        StringBuilder content=new StringBuilder();
        rect(content,0,770,595,72,"0.055 0.13 0.17");
        txt(content,40,802,25,"GymFlow",true,true);
        txt(content,40,779,11,"Comprobante interno de pago",true,true);
        txt(content,40,746,14,"Detalle de la operación",true,false);
        line(content,40,737,555,737);
        int y=719;
        y=row(content,y,"Referencia",c.referencia());
        y=row(content,y,"Fecha y hora",c.procesadoEn()==null?"—":FECHA.format(c.procesadoEn().atZoneSameInstant(ZoneId.of("America/Guayaquil")))+" (Ecuador)");
        y=row(content,y,"Estado",c.resultado());
        y=row(content,y,"Método",metodo(c.metodoPago(), c.leyenda()));
        y=row(content,y,"Concepto",c.concepto());
        y=row(content,y,"Plan",c.planNombre());
        y-=9;line(content,40,y,555,y);y-=28;
        txt(content,40,y,13,"Datos del comprador",true,false);y-=23;
        y=row(content,y,"Nombre",c.compradorNombre());
        y=row(content,y,"Documento",c.compradorDocumento());
        y=row(content,y,"Ciudad",c.compradorCiudad());
        y-=7;txt(content,40,y,13,"Establecimiento",true,false);y-=23;
        y=row(content,y,"Nombre",c.emisorNombre());
        y=row(content,y,"RUC (informado)",c.emisorRuc());
        y=row(content,y,"Dirección",c.emisorDireccion());
        y-=12;rect(content,40,y-33,515,46,"0.9 0.96 0.94");
        txt(content,54,y-13,12,"TOTAL PAGADO",true,false);
        txt(content,350,y-13,18,"USD "+c.importeUsd().toPlainString(),true,false);
        y-=61;
        if(c.recibidoUsd()!=null) y=row(content,y,"Efectivo recibido","USD "+c.recibidoUsd());
        if(c.cambioUsd()!=null) y=row(content,y,"Cambio","USD "+c.cambioUsd());
        line(content,40,133,555,133);
        txt(content,40,115,10,"Documento informativo. No constituye factura tributaria.",true,false);
        txt(content,40,99,9,"Sin autorización del SRI. Pide factura al gimnasio.",false,false);
        txt(content,40,63,9,"Referencia verificable en el historial de pagos de GymFlow.",false,false);
        return pdf(content.toString());
    }

    private static String metodo(String m,String leyenda){
        if("EFECTIVO".equals(m))return leyenda!=null&&leyenda.contains("SIMULADO")?"Efectivo simulado":"Efectivo en caja";
        if("TARJETA_PRUEBA".equals(m))return "Tarjeta de prueba (sin cargo bancario)";
        return "Simulación de pago (sin cargo real)";
    }
    private static int row(StringBuilder b,int y,String etiqueta,Object valor){
        txt(b,40,y,10,etiqueta,true,false);
        txt(b,204,y,10,valor==null||valor.toString().isBlank()?"No disponible":valor.toString(),false,false);
        return y-23;
    }
    private static String clean(String s){
        if(s==null)return "";
        return s.replaceAll("[\\r\\n\\t\\p{Cntrl}]"," ").replace('–','-').replace('—','-')
            .replace('·','-').replace('€','E').replaceAll("\\s+"," ").trim();
    }
    private static String escape(String s){
        String t=clean(s);
        if(t.length()>62)t=t.substring(0,59)+"...";
        return t.replace("\\","\\\\").replace("(","\\(").replace(")","\\)");
    }
    private static void txt(StringBuilder b,int x,int y,int size,String s,boolean bold,boolean white){
        b.append(white?"1 1 1 rg\n":"0.09 0.16 0.2 rg\n");
        b.append("BT /").append(bold?"F2":"F1").append(" ").append(size)
            .append(" Tf ").append(x).append(" ").append(y).append(" Td (").append(escape(s))
            .append(") Tj ET\n");
    }
    private static void line(StringBuilder b,int x,int y,int x2,int y2){
        b.append("0.79 0.83 0.83 RG 0.6 w ").append(x).append(' ').append(y)
            .append(" m ").append(x2).append(' ').append(y2).append(" l S\n");
    }
    private static void rect(StringBuilder b,int x,int y,int w,int h,String rgb){
        b.append(rgb).append(" rg ").append(x).append(' ').append(y).append(' ')
            .append(w).append(' ').append(h).append(" re f\n");
    }
    private static byte[] pdf(String draw){
        try{
            // PDF 1.4: xref calculada por bytes, con fuentes WinAnsi integradas.
            byte[] stream=draw.getBytes(PDF_TEXT);
            List<byte[]> objs=new ArrayList<>();
            objs.add("<< /Type /Catalog /Pages 2 0 R >>".getBytes(StandardCharsets.US_ASCII));
            objs.add("<< /Type /Pages /Kids [3 0 R] /Count 1 >>".getBytes(StandardCharsets.US_ASCII));
            objs.add("<< /Type /Page /Parent 2 0 R /MediaBox [0 0 595 842] /Resources << /Font << /F1 4 0 R /F2 5 0 R >> >> /Contents 6 0 R >>".getBytes(StandardCharsets.US_ASCII));
            objs.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.US_ASCII));
            objs.add("<< /Type /Font /Subtype /Type1 /BaseFont /Helvetica-Bold /Encoding /WinAnsiEncoding >>".getBytes(StandardCharsets.US_ASCII));
            ByteArrayOutputStream s=new ByteArrayOutputStream();
            s.write(("<< /Length "+stream.length+" >>\nstream\n").getBytes(StandardCharsets.US_ASCII));
            s.write(stream);s.write("\nendstream".getBytes(StandardCharsets.US_ASCII));objs.add(s.toByteArray());
            ByteArrayOutputStream out=new ByteArrayOutputStream();out.write("%PDF-1.4\n".getBytes(StandardCharsets.US_ASCII));
            List<Integer> pos=new ArrayList<>();pos.add(0);
            for(int i=0;i<objs.size();i++){
                pos.add(out.size());out.write((i+1+" 0 obj\n").getBytes(StandardCharsets.US_ASCII));
                out.write(objs.get(i));out.write("\nendobj\n".getBytes(StandardCharsets.US_ASCII));
            }
            int offset=out.size();
            out.write(("xref\n0 "+(objs.size()+1)+"\n0000000000 65535 f \n").getBytes(StandardCharsets.US_ASCII));
            for(int i=1;i<pos.size();i++)out.write((String.format(java.util.Locale.ROOT,"%010d 00000 n \n",pos.get(i))).getBytes(StandardCharsets.US_ASCII));
            out.write(("trailer\n<< /Size "+(objs.size()+1)+" /Root 1 0 R >>\nstartxref\n"+offset+"\n%%EOF\n").getBytes(StandardCharsets.US_ASCII));
            return out.toByteArray();
        }catch(IOException ex){throw new IllegalStateException("Error generando comprobante PDF",ex);}
    }
}
