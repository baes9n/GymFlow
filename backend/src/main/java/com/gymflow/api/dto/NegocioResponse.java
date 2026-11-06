package com.gymflow.api.dto;
import com.gymflow.api.model.ConfiguracionNegocio;
public record NegocioResponse(String nombreComercial,String razonSocial,String ruc,
 String direccion,String provincia,String ciudad,String telefono,String correo){
 public static NegocioResponse de(ConfiguracionNegocio n){return new NegocioResponse(n.getNombreComercial(),n.getRazonSocial(),n.getRuc(),n.getDireccion(),n.getProvincia(),n.getCiudad(),n.getTelefono(),n.getCorreo());}
}
