#!/usr/bin/env python3
"""GymFlow etapa 10: registro, datos de facturación y snapshot histórico.
   Crea clientes y un pago simulado que permanecen como evidencia.
"""
import getpass, json, uuid, urllib.request, urllib.error, sys
BASE='http://localhost:8081'
def request(method, path, data=None, token=None):
    headers={'Content-Type':'application/json'}
    if token:headers['Authorization']='Bearer '+token
    payload=json.dumps(data).encode() if data is not None else None
    req=urllib.request.Request(BASE+path,headers=headers,data=payload,method=method)
    try:
        with urllib.request.urlopen(req,timeout=15) as res:
            return res.status, json.loads(res.read() or '{}')
    except urllib.error.HTTPError as e:
        try: body=json.load(e)
        except Exception: body={'message':e.reason}
        return e.code,body

def check(name,ok,response=None):
    print(('OK ' if ok else 'ERROR ')+name)
    if not ok:
        if response: print(json.dumps(response,ensure_ascii=False)[:500])
        sys.exit(1)

admin_email=input('Correo ADMIN [admin@gymflow.local]: ').strip() or 'admin@gymflow.local'
admin_pw=getpass.getpass('Contraseña ADMIN: ')
status,login=request('POST','/api/auth/login',{'correo':admin_email,'password':admin_pw})
check('Login administrador',status==200,login)
admin=login['accessToken']
status,business=request('GET','/api/admin/negocio',token=admin)
check('Configuración de gimnasio',status==200 and 'nombreComercial' in business,business)
unique=uuid.uuid4().hex[:10]
pw='GymflowTest_2026!'
clientdata={'nombre':'Prueba','apellido':'Facturacion','correo':f'facturacion.{unique}@gymflow.local',
'password':pw,'telefono':'0991111111','tipoDocumento':'CEDULA','numeroDocumento':'0102030405',
'provincia':'Azuay','ciudad':'Cuenca','direccion':'Calle Inventada 123'}
status,user=request('POST','/api/auth/registro',clientdata)
check('Registro de cliente con identificación y dirección',status==201 and user.get('ciudad')=='Cuenca' and user.get('numeroDocumento')=='0102030405',user)
status,clogin=request('POST','/api/auth/login',{'correo':clientdata['correo'],'password':pw})
check('Inicio cliente',status==200,clogin)
client=clogin['accessToken']
# Probar un cambio de perfil posterior
status,updated=request('PUT','/api/cliente/perfil',{'tipoDocumento':'CEDULA','numeroDocumento':'0102030405',
'ciudad':'Quito','provincia':'Pichincha','direccion':'Av. Ejemplo 456','telefono':'0991111111'},client)
check('Edición segura del perfil',status==200 and updated.get('ciudad')=='Quito',updated)
status,plans=request('GET','/api/public/planes?pagina=0&tamano=50')
check('Consultar catálogo',status==200,plans)
items=plans.get('content',[])
if not items:
    print('SIN PLANES ACTIVOS: para completar la prueba crea un plan en administración. Las demás pruebas ya pasaron.')
    sys.exit(0)
plan=items[0]
status,checkout=request('POST','/api/cliente/pagos/tarjeta-prueba',{'planId':plan['id'],
 'numeroPrueba':'4242424242424242','titular':'CLIENTE PRUEBA','vencimientoMes':12,
 'vencimientoAnio':2090,'cvvPrueba':'123','claveIdempotencia':uuid.uuid4().hex},client)
check('Pago de prueba aprobado',status==201 and checkout.get('pago',{}).get('estado')=='APROBADO',checkout)
idp=checkout['pago']['id']
status,receipt=request('GET',f'/api/cliente/pagos/{idp}/comprobante',token=client)
check('Comprobante conserva comprador, emisor y concepto',status==200 and receipt.get('compradorCiudad')=='Quito' and receipt.get('datosHistoricos')==True and bool(receipt.get('concepto')),receipt)
status,edited=request('PUT','/api/cliente/perfil',{'tipoDocumento':'CEDULA','numeroDocumento':'0102030405',
 'ciudad':'Loja','provincia':'Loja','direccion':'Dirección nueva 789','telefono':'0991111111'},client)
check('Perfil actualizado después del cobro',status==200 and edited.get('ciudad')=='Loja',edited)
status,previous=request('GET',f'/api/cliente/pagos/{idp}/comprobante',token=client)
check('Recibo histórico NO cambia cuando cambia el cliente',status==200 and previous.get('compradorCiudad')=='Quito',previous)
status,forbidden=request('GET',f'/api/admin/pagos/{idp}/comprobante',token=client)
check('Cliente no accede a recibo administrativo',status==403,forbidden)
status,ar=request('GET',f'/api/admin/pagos/{idp}/comprobante',token=admin)
check('Admin consulta recibo de la transacción',status==200 and ar.get('referencia')==receipt.get('referencia'),ar)
print('\nPRUEBAS ETAPA 10 COMPLETADAS — evidencia guardada en PostgreSQL.')
print('Referencia de prueba:',receipt.get('referencia'))
print('No se procesó dinero bancario real.')
