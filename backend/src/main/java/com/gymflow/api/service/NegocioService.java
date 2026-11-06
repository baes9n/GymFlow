package com.gymflow.api.service;
import com.gymflow.api.model.ConfiguracionNegocio;
import com.gymflow.api.dto.*;
import com.gymflow.api.repository.ConfiguracionNegocioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
@Service
public class NegocioService {
 private final ConfiguracionNegocioRepository repo;
 public NegocioService(ConfiguracionNegocioRepository repo){this.repo=repo;}
 @Transactional(readOnly=true) public NegocioResponse ver(){return NegocioResponse.de(repo.findById(1L).orElseThrow());}
 @Transactional public NegocioResponse guardar(NegocioRequest x){
 ConfiguracionNegocio n=repo.findById(1L).orElseThrow();
 n.setNombreComercial(x.nombreComercial().strip());n.setRazonSocial(trim(x.razonSocial()));
 n.setRuc(trim(x.ruc()));n.setDireccion(trim(x.direccion()));n.setProvincia(trim(x.provincia()));
 n.setCiudad(trim(x.ciudad()));n.setTelefono(trim(x.telefono()));n.setCorreo(trim(x.correo()));
 return NegocioResponse.de(repo.saveAndFlush(n));
 }
 private static String trim(String s){return s==null||s.isBlank()?null:s.strip();}
}
