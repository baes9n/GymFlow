#!/usr/bin/env python3
"""GymFlow Etapa 07 - sesiones, series, progreso y privacidad.
Crea datos DEMO; no imprime contrasenas ni JWT. Requiere servidor :8081.
"""
import concurrent.futures
import getpass
import json
import secrets
import urllib.error
import urllib.request

BASE='http://127.0.0.1:8081'

def request(method,path,body=None,token=None):
    headers={'Accept':'application/json'}
    data=None
    if body is not None:
        headers['Content-Type']='application/json'
        data=json.dumps(body).encode()
    if token: headers['Authorization']='Bearer '+token
    req=urllib.request.Request(BASE+path,data=data,headers=headers,method=method)
    try:
        with urllib.request.urlopen(req,timeout=30) as res:
            raw=res.read()
            return res.status,json.loads(raw) if raw else {}
    except urllib.error.HTTPError as ex:
        raw=ex.read()
        try: response=json.loads(raw) if raw else {}
        except ValueError: response={'message':raw.decode(errors='replace')[:200]}
        return ex.code,response

def expect(msg,response,status):
    found,data=response
    good=found==status
    print(('OK  ' if good else 'ERROR  ')+f'{msg}: HTTP {found} (esperado {status})')
    if not good: raise AssertionError(f'{msg}: {str(data)[:500]}')
    return data

def check(msg,ok,extra=None):
    print(('OK  ' if ok else 'ERROR  ')+msg)
    if not ok: raise AssertionError(f'{msg}: {str(extra)[:500]}')

def login(email,password):
    return expect('Login '+email,request('POST','/api/auth/login',{
        'correo':email,'password':password}),200)['accessToken']

def main():
    admin_email=input('Correo ADMIN [admin@gymflow.local]: ').strip() or 'admin@gymflow.local'
    admin=login(admin_email,getpass.getpass('Contrasena ADMIN: '))
    suffix=secrets.token_hex(6)
    def coach(name):
        email=f'coach07.{name}.{suffix}@gymflow.local'; password=secrets.token_urlsafe(22)
        u=expect('Crear entrenador',request('POST','/api/admin/usuarios',{
            'nombre':'Entrenador','apellido':'Demo','correo':email,'password':password,'rol':'ENTRENADOR'
        },admin),201)
        return u['id'],login(email,password)
    def client(name):
        email=f'cliente07.{name}.{suffix}@gymflow.local'; password=secrets.token_urlsafe(22)
        u=expect('Crear cliente',request('POST','/api/auth/registro',{
            'nombre':'Cliente','apellido':'Demo','correo':email,'password':password
        }),201)
        return u['id'],login(email,password)

    coach_id,coach_token=coach('principal')
    other_coach_id,other_coach=coach('ajeno')
    client_id,client_token=client('principal')
    other_id,other_token=client('ajeno')
    plan=expect('Crear plan',request('POST','/api/admin/planes',{
        'nombre':'Progreso07_'+suffix,'descripcion':'Plan demo para entrenamientos',
        'precioUsd':27.00,'duracionDias':30
    },admin),201)
    expect('Vincular primer cliente',request('POST',f'/api/admin/entrenadores/{coach_id}/clientes/{client_id}',token=admin),201)
    expect('Vincular cliente sin pago',request('POST',f'/api/admin/entrenadores/{coach_id}/clientes/{other_id}',token=admin),201)
    squat=expect('Crear ejercicio principal',request('POST','/api/entrenador/ejercicios',{
        'nombre':'Sentadilla07 '+suffix,'grupoMuscular':'Piernas','equipo':'Barra'
    },coach_token),201)
    row=expect('Crear ejercicio secundario',request('POST','/api/entrenador/ejercicios',{
        'nombre':'Remo07 '+suffix,'grupoMuscular':'Espalda','equipo':'Barra'
    },coach_token),201)
    routine=expect('Crear rutina',request('POST','/api/entrenador/rutinas',{
        'nombre':'Fuerza 07 '+suffix,'descripcion':'Demo de fuerza',
        'ejercicios':[
            {'ejercicioId':squat['id'],'orden':1,'seriesObjetivo':3,'repsObjetivo':10,
              'descansoSeg':60,'cargaObjetivoKg':25.0},
            {'ejercicioId':row['id'],'orden':2,'seriesObjetivo':2,'repsObjetivo':12,
              'descansoSeg':90,'cargaObjetivoKg':30.0}
        ]
    },coach_token),201)
    details=routine['ejercicios']
    re_id=details[0]['id']
    other_re_id=details[1]['id']
    check('Rutina conserva dos ejercicios',len(details)==2,routine)
    expect('Sin membresia no puede asignarse rutina',request('POST',f'/api/entrenador/rutinas/{routine["id"]}/asignaciones',
        {'clienteId':other_id},coach_token),409)
    expect('Cliente activa membresia con pago DEMO',request('POST','/api/cliente/pagos/simular',{
        'planId':plan['id'],'escenario':'APROBAR','claveIdempotencia':'progreso07_'+secrets.token_hex(18)
    },client_token),201)
    assignment=expect('Asignar rutina',request('POST',f'/api/entrenador/rutinas/{routine["id"]}/asignaciones',
        {'clienteId':client_id},coach_token),201)
    aid=assignment['id']
    start_body={'asignacionRutinaId':aid}
    expect('Sesion ajena no se inicia',request('POST','/api/cliente/entrenamientos/sesiones',start_body,other_token),404)
    start=expect('Iniciar sesion',request('POST','/api/cliente/entrenamientos/sesiones',start_body,client_token),201)
    sid=start['id']
    check('Sesion EN_CURSO correcta',start['estado']=='EN_CURSO' and start['clienteId']==client_id,start)
    expect('Bloquear segunda sesion simultanea',request('POST','/api/cliente/entrenamientos/sesiones',start_body,client_token),409)
    expect('No finalizar sin series',request('PATCH',f'/api/cliente/entrenamientos/sesiones/{sid}/finalizar',{'notas':'Listo'},client_token),409)
    sr={'rutinaEjercicioId':re_id,'numeroSerie':1,'repeticiones':10,'cargaKg':25.00}
    expect('Rechazar carga negativa',request('POST',f'/api/cliente/entrenamientos/sesiones/{sid}/series',dict(sr,cargaKg=-2),client_token),400)
    expect('Rechazar numero mayor al objetivo',request('POST',f'/api/cliente/entrenamientos/sesiones/{sid}/series',dict(sr,numeroSerie=4),client_token),400)
    first=expect('Registrar serie real',request('POST',f'/api/cliente/entrenamientos/sesiones/{sid}/series',sr,client_token),201)
    check('Valores conservados',first['numeroSerie']==1 and first['repeticiones']==10 and float(first['cargaKg'])==25,first)
    expect('Duplicado rechazado',request('POST',f'/api/cliente/entrenamientos/sesiones/{sid}/series',sr,client_token),409)
    expect('Otra persona no puede registrar en mi sesion',request('POST',f'/api/cliente/entrenamientos/sesiones/{sid}/series',sr,other_token),404)
    expect('Registrar serie de segundo ejercicio',request('POST',f'/api/cliente/entrenamientos/sesiones/{sid}/series',{
        'rutinaEjercicioId':other_re_id,'numeroSerie':1,'repeticiones':12,'cargaKg':30
    },client_token),201)
    done=expect('Finalizar sesion',request('PATCH',f'/api/cliente/entrenamientos/sesiones/{sid}/finalizar',{'notas':'Sesión terminada'},client_token),200)
    check('Completada con series persistidas',done['estado']=='COMPLETADA' and len(done['series'])==2,done)
    expect('No finalizar dos veces',request('PATCH',f'/api/cliente/entrenamientos/sesiones/{sid}/finalizar',{},client_token),409)
    expect('No escribir en sesion finalizada',request('POST',f'/api/cliente/entrenamientos/sesiones/{sid}/series',sr,client_token),409)
    own=expect('Historial personal',request('GET','/api/cliente/entrenamientos/sesiones',token=client_token),200)
    check('Historial contiene sesion',any(x['id']==sid for x in own['content']),own)
    expect('Sesion de otro cliente no visible',request('GET',f'/api/cliente/entrenamientos/sesiones/{sid}',token=other_token),404)
    summary=expect('Resumen entrenamientos',request('GET','/api/cliente/entrenamientos/resumen',token=client_token),200)
    check('Resumen contiene sesion completada',summary['sesionesCompletadas']>=1 and summary['sesionesEnCurso']==0,summary)
    expect('Entrenador ve sesiones de alumno',request('GET',f'/api/entrenador/clientes/{client_id}/sesiones',token=coach_token),200)
    expect('Entrenador ajeno rechazado',request('GET',f'/api/entrenador/clientes/{client_id}/sesiones',token=other_coach),403)
    expect('Cliente no entra al panel del entrenador',request('GET',f'/api/entrenador/clientes/{client_id}/sesiones',token=client_token),403)
    expect('Sin JWT no consulta historial',request('GET','/api/cliente/entrenamientos/sesiones'),401)
    before=expect('Puntos para graficas',request('GET',f'/api/cliente/progreso/ejercicios/{squat["id"]}',token=client_token),200)
    check('Puntos solo sesiones completadas',len(before)==1 and float(before[0]['cargaKg'])==25,before)

    # Segunda sesion, con carga superior para demostrar serie temporal de progreso.
    second=expect('Iniciar siguiente sesion',request('POST','/api/cliente/entrenamientos/sesiones',start_body,client_token),201)
    sid2=second['id']
    expect('Registrar mayor carga',request('POST',f'/api/cliente/entrenamientos/sesiones/{sid2}/series',{
        'rutinaEjercicioId':re_id,'numeroSerie':1,'repeticiones':10,'cargaKg':27.50
    },client_token),201)
    expect('Completar segunda sesion',request('PATCH',f'/api/cliente/entrenamientos/sesiones/{sid2}/finalizar',{'notas':'Mejor carga'},client_token),200)
    points=expect('Consultar puntos de progreso',request('GET',f'/api/cliente/progreso/ejercicios/{squat["id"]}',token=client_token),200)
    check('Grafica cronologica 25 a 27.5 kg',len(points)==2 and float(points[0]['cargaKg'])==25 and float(points[1]['cargaKg'])==27.5,points)
    coach_points=expect('Entrenador autorizado ve progreso deportivo',request('GET',
        f'/api/entrenador/clientes/{client_id}/progreso/ejercicios/{squat["id"]}',token=coach_token),200)
    check('Valores coinciden',len(coach_points)==2,coach_points)
    expect('Entrenador ajeno no consulta progreso',request('GET',
        f'/api/entrenador/clientes/{client_id}/progreso/ejercicios/{squat["id"]}',token=other_coach),403)
    expect('Limite de puntos incorrecto',request('GET',f'/api/cliente/progreso/ejercicios/{squat["id"]}?limite=101',token=client_token),400)

    expect('Medida corporal vacia rechazada',request('POST','/api/cliente/progreso/medidas',{},client_token),400)
    expect('Peso negativo rechazado',request('POST','/api/cliente/progreso/medidas',{'pesoKg':-2},client_token),400)
    measure=expect('Registrar medidas personales',request('POST','/api/cliente/progreso/medidas',{
        'pesoKg':74.50,'alturaCm':170.00,'cinturaCm':82.0,'observacion':'Registro DEMO'
    },client_token),201)
    check('Medida retorna valores',float(measure['pesoKg'])==74.5,measure)
    measures=expect('Historial de medidas personales',request('GET','/api/cliente/progreso/medidas',token=client_token),200)
    check('Medida incluida',any(x['id']==measure['id'] for x in measures['content']),measures)
    other_measures=expect('Otro cliente consulta medidas propias',request('GET','/api/cliente/progreso/medidas',token=other_token),200)
    check('Otro cliente no ve nuestras medidas',other_measures['totalElements']==0,other_measures)
    expect('Entrenador no puede acceder a medidas privadas de cliente',request('GET','/api/cliente/progreso/medidas',token=coach_token),403)
    expect('Paginacion negativa bloqueada',request('GET','/api/cliente/progreso/medidas?pagina=-1',token=client_token),400)

    # Dos aperturas simultaneas deben terminar con una unica sesion en curso.
    def parallel(_):return request('POST','/api/cliente/entrenamientos/sesiones',start_body,client_token)
    with concurrent.futures.ThreadPoolExecutor(max_workers=2) as executor:
        results=list(executor.map(parallel,range(2)))
    check('Concurrencia: una sesion creada y un conflicto',sorted(x[0] for x in results)==[201,409],results)
    pending=[x[1]['id'] for x in results if x[0]==201][0]
    expect('Cancelar sesion en curso sin series',request('PATCH',f'/api/cliente/entrenamientos/sesiones/{pending}/cancelar',token=client_token),200)
    expect('No cancelar dos veces',request('PATCH',f'/api/cliente/entrenamientos/sesiones/{pending}/cancelar',token=client_token),409)
    check('Registro de pruebas conserva historia de sesiones',sid!=sid2!=pending)
    expect('Desactivar plan demo',request('PATCH',f'/api/admin/planes/{plan["id"]}/estado',{'activo':False},admin),200)
    print('\nPRUEBAS ETAPA 07 COMPLETADAS')
    print('Sesiones, series y medidas DEMO conservadas en PostgreSQL; no se hizo ningun pago real.')
    print('El frontend podra representar graficas con los puntos cronologicos del endpoint de progreso.')

if __name__=='__main__':
    try:main()
    except (AssertionError,urllib.error.URLError,KeyError,TypeError,ValueError) as exc:
        raise SystemExit('ERROR EN PRUEBA ETAPA 07: '+str(exc))
