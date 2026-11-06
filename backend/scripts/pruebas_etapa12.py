#!/usr/bin/env python3
"""Pruebas iniciales de roles y terminales para GymFlow Access.
Este script NO simula el escaneo físico: compruébalo desde la cámara en /terminal.
Crea y revoca una terminal en la base de datos; nunca imprime su clave.
"""
import getpass, json, uuid, urllib.request, urllib.error, sys
BASE='http://localhost:8081'
def req(method,path,body=None,token=None,key=None):
 headers={'Content-Type':'application/json'}
 if token: headers['Authorization']='Bearer '+token
 if key: headers['X-Terminal-Key']=key
 payload=json.dumps(body).encode() if body is not None else None
 try:
  with urllib.request.urlopen(urllib.request.Request(BASE+path,data=payload,headers=headers,method=method),timeout=15) as r:
   return r.status,json.loads(r.read() or '{}')
 except urllib.error.HTTPError as e:
  try: data=json.load(e)
  except: data={}
  return e.code,data

def check(desc,ok):
 print(('OK' if ok else 'ERROR'),desc)
 if not ok: sys.exit(1)

print('GymFlow Access / Etapa 12')
email=input('Correo del administrador [admin@gymflow.local]: ').strip() or 'admin@gymflow.local'
pw=getpass.getpass('Contraseña de administrador: ')
status,data=req('POST','/api/auth/login',{'correo':email,'password':pw})
check('Inicio de sesión del administrador',status==200)
admin=data['accessToken']
status,data=req('POST','/api/admin/acceso/terminales',{'nombre':'QA acceso '+uuid.uuid4().hex[:6]},admin)
check('Crear terminal protegida',status==201 and data.get('claveUnaSolaVez','').startswith('GFT-'))
terminal_id=data['terminal']['id']; key=data['claveUnaSolaVez']
status,listing=req('GET','/api/admin/acceso/terminales',token=admin)
check('Listar dispositivos autorizados',status==200 and any(x['id']==terminal_id for x in listing))
status,_=req('POST','/api/acceso/registrar',{'codigo':'GF1-'+uuid.uuid4().hex},key=key)
check('Código inválido no registra asistencia',status in (400,410))
status,_=req('POST','/api/acceso/registrar',{'codigo':'GF1-'+uuid.uuid4().hex})
check('Terminal sin clave rechazada',status==401)
status,_=req('POST','/api/cliente/acceso/qr',{},admin)
check('Administrador no puede generar QR como cliente',status==403)
status,revoked=req('PATCH',f'/api/admin/acceso/terminales/{terminal_id}/revocar',{},admin)
check('Revocar dispositivo inmediatamente',status==200 and not revoked['activa'])
status,_=req('POST','/api/acceso/registrar',{'codigo':'GF1-'+uuid.uuid4().hex},key=key)
check('Clave revocada deja de funcionar',status==401)
print('\\nPruebas de control y permisos superadas. Prueba el QR real usando cliente y cámara.')
