#!/usr/bin/env python3
"""GymFlow etapa 06: prueba de entrenador, ejercicios, rutinas y privacidad.
Genera datos DEMO, no publica ni imprime credenciales/JWT.
Requiere ADMIN existente y API iniciada en 127.0.0.1:8081.
"""
import getpass
import json
import secrets
import urllib.error
import urllib.parse
import urllib.request

BASE = 'http://127.0.0.1:8081'

def request(method, path, body=None, token=None):
    headers = {'Accept': 'application/json'}
    data = None
    if body is not None:
        headers['Content-Type'] = 'application/json'
        data = json.dumps(body).encode()
    if token:
        headers['Authorization'] = 'Bearer ' + token
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=25) as response:
            raw = response.read()
            return response.status, json.loads(raw) if raw else {}
    except urllib.error.HTTPError as exc:
        raw = exc.read()
        try:
            payload = json.loads(raw) if raw else {}
        except ValueError:
            payload = {'mensaje': raw.decode(errors='replace')[:300]}
        return exc.code, payload

def expected(title, status, wanted, data=None):
    good = status == wanted
    print(('OK  ' if good else 'ERROR  ') + f'{title}: HTTP {status} (esperado {wanted})')
    if not good:
        raise AssertionError(f'{title}: {str(data)[:600]}')

def check(title, good, data=None):
    print(('OK  ' if good else 'ERROR  ') + title)
    if not good:
        raise AssertionError(f'{title}: {str(data)[:600]}')

def login(email, password):
    status, data = request('POST', '/api/auth/login', {'correo':email,'password':password})
    expected('Login ' + email, status, 200, data)
    return data['accessToken']

def add_client(suffix):
    email = f'deporte.{suffix}@gymflow.local'
    password = secrets.token_urlsafe(22)
    status, data = request('POST','/api/auth/registro',{
        'nombre':'Cliente','apellido':'Deportivo','correo':email,'password':password})
    expected('Registrar cliente',status,201,data)
    return data['id'],login(email,password)

def add_coach(admin,suffix):
    email = f'entrenador.{suffix}@gymflow.local'
    password = secrets.token_urlsafe(22)
    status,data=request('POST','/api/admin/usuarios',{
        'nombre':'Entrenador','apellido':'Demo','correo':email,
        'password':password,'rol':'ENTRENADOR'},admin)
    expected('Crear entrenador',status,201,data)
    return data['id'], login(email,password)

def main():
    email = input('Correo ADMIN [admin@gymflow.local]: ').strip() or 'admin@gymflow.local'
    password = getpass.getpass('Contrasena ADMIN: ')
    admin = login(email,password)
    suffix = secrets.token_hex(6)
    coach_id, coach = add_coach(admin, suffix)
    other_coach_id, other_coach = add_coach(admin, 'otro.' + suffix)
    client_id, client = add_client('a.' + suffix)
    without_id, without = add_client('b.' + suffix)

    status,plan=request('POST','/api/admin/planes',{
        'nombre':'Deporte '+suffix,'descripcion':'Plan demo para etapa 06',
        'precioUsd':25.00,'duracionDias':30},admin)
    expected('Crear plan demo',status,201,plan)
    status,payment=request('POST','/api/cliente/pagos/simular',{
        'planId':plan['id'],'escenario':'APROBAR',
        'claveIdempotencia':'deporte06_'+secrets.token_hex(18)},client)
    expected('Activar membresia de primer cliente',status,201,payment)

    # La relacion se crea por ADMIN y no por el entrenador.
    status,relation=request('POST',f'/api/admin/entrenadores/{coach_id}/clientes/{client_id}',token=admin)
    expected('Vincular cliente con entrenador',status,201,relation)
    check('Vinculo activo y correcto',relation['activo'] and relation['clienteId']==client_id)
    status,_=request('POST',f'/api/admin/entrenadores/{coach_id}/clientes/{client_id}',token=admin)
    expected('Vinculo duplicado bloqueado',status,409)
    status,_=request('POST',f'/api/admin/entrenadores/{coach_id}/clientes/{without_id}',token=admin)
    expected('Vincular segundo cliente sin membresia',status,201)
    status,lista=request('GET','/api/entrenador/clientes',token=coach)
    expected('Entrenador lista sus clientes',status,200,lista)
    check('Listado del entrenador incluye ambas relaciones',lista['totalElements']==2)
    status,_=request('GET','/api/entrenador/clientes',token=client)
    expected('Cliente no puede listar alumnos de entrenador',status,403)

    status,bench=request('POST','/api/entrenador/ejercicios',{
        'nombre':'Sentadilla '+suffix,'descripcion':'Sentadilla con tecnica controlada',
        'grupoMuscular':'Piernas','equipo':'Barra'},coach)
    expected('Crear ejercicio de pierna',status,201,bench)
    status,row=request('POST','/api/entrenador/ejercicios',{
        'nombre':'Remo '+suffix,'grupoMuscular':'Espalda','equipo':'Mancuerna'},coach)
    expected('Crear ejercicio de espalda',status,201,row)
    status,lista=request('GET','/api/entrenador/ejercicios?buscar='+urllib.parse.quote(suffix),token=coach)
    expected('Buscar ejercicios por nombre',status,200,lista)
    check('Catalogo recupera ejercicios creados',lista['totalElements']>=2)
    status,_=request('POST','/api/entrenador/ejercicios',{
        'nombre':'','grupoMuscular':'Pecho'},coach)
    expected('Ejercicio sin nombre rechazado',status,400)

    # Rutina: dos ejercicios, series, repeticiones, descanso y carga objetivo.
    items=[
        {'ejercicioId':bench['id'],'orden':1,'seriesObjetivo':3,'repsObjetivo':10,
         'descansoSeg':90,'cargaObjetivoKg':25.50,'notas':'Controlar tecnica'},
        {'ejercicioId':row['id'],'orden':2,'seriesObjetivo':4,'repsObjetivo':12,
         'descansoSeg':60,'cargaObjetivoKg':14.00}
    ]
    status,_=request('POST','/api/entrenador/rutinas',{
        'nombre':'Rutina invalida '+suffix,'ejercicios':[items[0],{**items[1],'orden':1}]},coach)
    expected('Ordenes duplicados bloqueados',status,400)
    status,_=request('POST','/api/entrenador/rutinas',{
        'nombre':'Rutina invalida '+suffix,'ejercicios':[{**items[0],'seriesObjetivo':0}]},coach)
    expected('Series objetivo invalidas bloqueadas',status,400)
    status,routine=request('POST','/api/entrenador/rutinas',{
        'nombre':'Full body '+suffix,'descripcion':'Trabajo de fuerza inicial',
        'ejercicios':items},coach)
    expected('Crear rutina completa',status,201,routine)
    routine_id=routine['id']
    check('Rutina conserva dos ejercicios y sus objetivos',len(routine['ejercicios'])==2 and
        routine['ejercicios'][0]['seriesObjetivo']==3,routine)
    status,detail=request('GET',f'/api/entrenador/rutinas/{routine_id}',token=coach)
    expected('Entrenador consulta detalle',status,200,detail)
    status,_=request('GET',f'/api/entrenador/rutinas/{routine_id}',token=other_coach)
    expected('Otro entrenador no ve rutina ajena',status,404)

    status,_=request('POST',f'/api/entrenador/rutinas/{routine_id}/asignaciones',
                     {'clienteId':without_id},coach)
    expected('Cliente sin membresia no recibe rutina',status,409)
    status,assigned=request('POST',f'/api/entrenador/rutinas/{routine_id}/asignaciones',
                           {'clienteId':client_id},coach)
    expected('Asignar rutina a cliente con membresia',status,201,assigned)
    check('Asignacion relacionada con rutina y cliente',assigned['clienteId']==client_id and
        assigned['rutina']['id']==routine_id,assigned)
    status,_=request('POST',f'/api/entrenador/rutinas/{routine_id}/asignaciones',
                     {'clienteId':client_id},coach)
    expected('Asignacion activa duplicada bloqueada',status,409)
    status,own=request('GET','/api/cliente/rutinas',token=client)
    expected('Cliente consulta rutinas propias',status,200,own)
    check('Cliente ve exactamente una rutina',own['totalElements']==1 and
        own['content'][0]['rutina']['id']==routine_id,own)
    status,other=request('GET','/api/cliente/rutinas',token=without)
    expected('Otro cliente consulta rutinas propias',status,200,other)
    check('Segundo cliente no ve rutina ajena',other['totalElements']==0,other)
    status,_=request('GET','/api/cliente/rutinas',token=coach)
    expected('Entrenador no usa endpoint del cliente',status,403)
    status,_=request('GET','/api/cliente/rutinas')
    expected('Sin JWT no consulta rutinas',status,401)
    status,assignments=request('GET',f'/api/entrenador/rutinas/{routine_id}/asignaciones',token=coach)
    expected('Entrenador consulta asignaciones vigentes',status,200,assignments)
    check('Un alumno visible para entrenador',assignments['totalElements']==1)

    status,removed=request('DELETE',f'/api/admin/entrenadores/{coach_id}/clientes/{client_id}',token=admin)
    expected('Desvincular alumno',status,200,removed)
    check('Vinculo ahora inactivo',not removed['activo'])
    status,assignments=request('GET',f'/api/entrenador/rutinas/{routine_id}/asignaciones',token=coach)
    expected('Entrenador no consulta asignacion de alumno desvinculado',status,200,assignments)
    check('Asignacion de alumno desvinculado se oculta al entrenador',assignments['totalElements']==0)
    status,own=request('GET','/api/cliente/rutinas',token=client)
    expected('Cliente conserva historial de rutina asignada',status,200,own)
    check('Historial del cliente no desaparece',own['totalElements']==1)
    status,_=request('POST',f'/api/entrenador/rutinas/{routine_id}/asignaciones',
                     {'clienteId':client_id},coach)
    expected('No asignar sin vinculo activo',status,403)

    status,archived=request('PATCH',f'/api/entrenador/rutinas/{routine_id}/archivar',token=coach)
    expected('Archivar rutina',status,200,archived)
    check('Rutina marcada inactiva',not archived['activa'])
    status,_=request('POST',f'/api/entrenador/rutinas/{routine_id}/asignaciones',
                     {'clienteId':without_id},coach)
    expected('Rutina archivada no se reasigna',status,409)
    status,_=request('GET','/api/entrenador/rutinas?pagina=-1',token=coach)
    expected('Paginacion invalida rechazada',status,400)
    status,_=request('PATCH',f'/api/admin/planes/{plan["id"]}/estado',{'activo':False},admin)
    expected("Desactivar plan demo al terminar",status,200)
    print('\nPRUEBAS ETAPA 06 COMPLETADAS')
    print('Rutinas, ejercicios, asignaciones y datos de demostracion conservados en PostgreSQL.')
    print('No se procesaron tarjetas ni dinero real.')

if __name__ == '__main__':
    try:
        main()
    except (AssertionError,urllib.error.URLError,KeyError,TypeError) as exc:
        raise SystemExit('ERROR EN ETAPA 06: '+str(exc))
