#!/usr/bin/env python3
"""GymFlow etapa 09: pagos con tarjetas de prueba + caja en modo DEMO.
Nunca registra efectivo como real. No revela contraseñas ni tokens.
"""
import getpass, secrets, json, urllib.request, urllib.error, datetime
BASE='http://localhost:8081'
def call(method,path,data=None,token=None):
    headers={'Accept':'application/json'}
    if token: headers['Authorization']='Bearer '+token
    raw=None
    if data is not None:
        raw=json.dumps(data).encode();headers['Content-Type']='application/json'
    q=urllib.request.Request(BASE+path,data=raw,headers=headers,method=method)
    try:
        with urllib.request.urlopen(q,timeout=25) as r: return r.status,json.load(r)
    except urllib.error.HTTPError as e:
        try: body=json.loads(e.read())
        except Exception: body={}
        return e.code,body

def must(label,answer,expected):
    code,body=answer
    if code != expected:raise AssertionError(f'{label}: HTTP {code}, esperado {expected}: {body}')
    print('OK ',label,'HTTP',code)
    return body

def yes(label,cond):
    if not cond:raise AssertionError(label)
    print('OK ',label)

def main():
    admin_email=input('Correo ADMIN [admin@gymflow.local]: ').strip() or 'admin@gymflow.local'
    admin=must('Login admin',call('POST','/api/auth/login',{'correo':admin_email,'password':getpass.getpass('Contraseña ADMIN: ')}),200)['accessToken']
    suffix=secrets.token_hex(6)
    def cliente(label):
        correo=f'pagos09.{label}.{suffix}@gymflow.local';password=secrets.token_urlsafe(20)
        u=must('Registrar cliente '+label,call('POST','/api/auth/registro',{'nombre':'Prueba','apellido':label,'correo':correo,'password':password}),201)
        token=must('Login cliente '+label,call('POST','/api/auth/login',{'correo':correo,'password':password}),200)['accessToken']
        return u['id'],token
    a,atoken=cliente('tarjeta')
    b,btoken=cliente('efectivo')
    plan=must('Crear plan',call('POST','/api/admin/planes',{'nombre':'Caja09_'+suffix,'precioUsd':19.95,'duracionDias':30,'descripcion':'Prueba de cobros'},admin),201)['id']
    def tarjeta(numero,clave):
        return {'planId':plan,'numeroPrueba':numero,'titular':'CLIENTE PRUEBA','vencimientoMes':12,
                'vencimientoAnio':datetime.date.today().year+1,'cvvPrueba':'123','claveIdempotencia':clave}
    k='gf9_'+secrets.token_hex(17)
    decline=must('Tarjeta de prueba rechazada',call('POST','/api/cliente/pagos/tarjeta-prueba',tarjeta('4000000000000002',k),atoken),201)
    yes('Rechazo no activa membresía',decline['pago']['estado']=='RECHAZADO' and decline['membresia'] is None)
    must('Reintento idempotente rechazado',call('POST','/api/cliente/pagos/tarjeta-prueba',tarjeta('4000000000000002',k),atoken),200)
    k2='gf9_'+secrets.token_hex(17)
    approved=must('Tarjeta aprobada',call('POST','/api/cliente/pagos/tarjeta-prueba',tarjeta('4242424242424242',k2),atoken),201)
    yes('Membresía se activa',approved['pago']['estado']=='APROBADO' and approved['membresia']['estado']=='ACTIVA')
    repeat=must('Reintento aprobado sin duplicado',call('POST','/api/cliente/pagos/tarjeta-prueba',tarjeta('4242424242424242',k2),atoken),200)
    yes('Mismo pago y vencimiento',repeat['pago']['id']==approved['pago']['id'] and repeat['membresia']['venceEn']==approved['membresia']['venceEn'])
    must('Tarjeta desconocida rechazada',call('POST','/api/cliente/pagos/tarjeta-prueba',tarjeta('5555555555554444','gf9_'+secrets.token_hex(17)),atoken),400)
    receipt=must('Comprobante cliente',call('GET',f'/api/cliente/pagos/{approved["pago"]["id"]}/comprobante',token=atoken),200)
    yes('Comprobante sin numero completo ni CVV', '4242424242424242' not in json.dumps(receipt) and 'cvv' not in json.dumps(receipt).lower())
    cashreq={'clienteId':b,'planId':plan,'recibidoUsd':30,'observacion':'PRUEBA AUTOMÁTICA: NO SE RECIBIÓ EFECTIVO',
             'modoPrueba':True,'claveIdempotencia':'gf9_'+secrets.token_hex(17)}
    must('Cliente no puede cobrar en caja',call('POST','/api/admin/pagos/efectivo',cashreq,btoken),403)
    cash=must('Cobro caja en modo prueba',call('POST','/api/admin/pagos/efectivo',cashreq,admin),201)
    yes('Cambio exacto y cajero identificado',abs(float(cash['pago']['cambioUsd'])-10.05)<0.0001 and cash['pago']['cajeroId']>0)
    yes('Cobro test no cuenta como efectivo real',cash['pago']['entorno']=='SIMULADO')
    cash2=must('Repetir caja sin duplicar',call('POST','/api/admin/pagos/efectivo',cashreq,admin),200)
    yes('Mismo ID en caja',cash2['pago']['id']==cash['pago']['id'])
    cashdoc=must('Comprobante admin',call('GET',f'/api/admin/pagos/{cash["pago"]["id"]}/comprobante',token=admin),200)
    yes('Constancia señala simulación', 'SIMULADO' in cashdoc['leyenda'])
    must('Historial administrativo',call('GET','/api/admin/pagos?pagina=0&tamano=20',token=admin),200)
    must('Resumen separado',call('GET','/api/admin/pagos/resumen',token=admin),200)
    must('Desactivar plan de pruebas',call('PATCH',f'/api/admin/planes/{plan}/estado',{'activo':False},admin),200)
    print('\nPRUEBAS ETAPA 09 COMPLETADAS. No se usaron tarjetas ni efectivo reales.')
if __name__=='__main__':main()
