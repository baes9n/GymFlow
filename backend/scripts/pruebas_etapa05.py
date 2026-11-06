#!/usr/bin/env python3
"""Pruebas integradas de asistencia para GymFlow (Etapa 05).

Requiere API en localhost:8081 y usuario ADMIN. Genera clientes, un plan, un pago
aprobado/rechazado y una asistencia historica. No muestra claves ni JWT.
"""
import getpass
import json
import secrets
import urllib.error
import urllib.parse
import urllib.request
from concurrent.futures import ThreadPoolExecutor
from datetime import datetime
from zoneinfo import ZoneInfo

BASE = 'http://127.0.0.1:8081'


def peticion(method, path, payload=None, token=None):
    headers = {'Accept': 'application/json'}
    data = None
    if payload is not None:
        headers['Content-Type'] = 'application/json'
        data = json.dumps(payload).encode('utf-8')
    if token is not None:
        headers['Authorization'] = 'Bearer ' + token
    req = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(req, timeout=25) as res:
            txt = res.read().decode('utf-8')
            return res.status, json.loads(txt) if txt else {}
    except urllib.error.HTTPError as exc:
        txt = exc.read().decode('utf-8')
        try:
            return exc.code, json.loads(txt) if txt else {}
        except ValueError:
            return exc.code, {'mensaje': txt[:200]}


def comprobar(etiqueta, actual, esperado, contenido=None):
    print(('OK  ' if actual == esperado else 'ERROR  ')
          + f'{etiqueta}: HTTP {actual} (esperado {esperado})')
    if actual != esperado:
        raise AssertionError(f'{etiqueta}: {str(contenido)[:500]}')


def verificar(etiqueta, condicion):
    print(('OK  ' if condicion else 'ERROR  ') + etiqueta)
    if not condicion:
        raise AssertionError(etiqueta)


def login(correo, password):
    codigo, res = peticion('POST', '/api/auth/login', {'correo': correo, 'password': password})
    comprobar('Login ' + correo, codigo, 200, res)
    return res['accessToken']


def registrar_cliente(suffix):
    correo = f'asistencias.{suffix}@gymflow.local'
    password = secrets.token_urlsafe(24)
    codigo, cliente = peticion('POST', '/api/auth/registro', {
        'nombre': 'Persona', 'apellido': 'Asistencia',
        'correo': correo, 'password': password
    })
    comprobar('Crear cliente de prueba', codigo, 201, cliente)
    return cliente['id'], login(correo, password)


def compra(plan_id, escenario, token):
    codigo, respuesta = peticion('POST', '/api/cliente/pagos/simular', {
        'planId': plan_id,
        'escenario': escenario,
        'claveIdempotencia': 'asist05_' + secrets.token_hex(16)
    }, token)
    comprobar('Compra simulada ' + escenario, codigo, 201, respuesta)
    return respuesta


def main():
    correo_admin = input('Correo ADMIN [admin@gymflow.local]: ').strip() or 'admin@gymflow.local'
    pw = getpass.getpass('Contrasena ADMIN: ')
    admin = login(correo_admin, pw)
    suf = secrets.token_hex(6)

    codigo, plan = peticion('POST', '/api/admin/planes', {
        'nombre': 'Asistencia-' + suf,
        'descripcion': 'Plan de prueba para control de accesos',
        'precioUsd': 12.00,
        'duracionDias': 30
    }, admin)
    comprobar('Crear plan para asistencia', codigo, 201, plan)
    plan_id = plan['id']

    sin_id, sin_token = registrar_cliente('sin.' + suf)
    cliente_id, token = registrar_cliente('principal.' + suf)
    otro_id, otro_token = registrar_cliente('otro.' + suf)

    codigo, cuerpo = peticion('POST', '/api/admin/asistencias', {'clienteId': sin_id}, admin)
    comprobar('Cliente sin membresia no ingresa', codigo, 409, cuerpo)
    compra(plan_id, 'RECHAZAR', token)
    codigo, cuerpo = peticion('POST', '/api/admin/asistencias', {'clienteId': cliente_id}, admin)
    comprobar('Pago rechazado no permite ingresar', codigo, 409, cuerpo)

    aprobado = compra(plan_id, 'APROBAR', token)
    verificar('Cliente ya tiene membresia ACTIVA',
             aprobado['membresia'] is not None
             and aprobado['membresia']['estado'] == 'ACTIVA')

    codigo, entrada = peticion('POST', '/api/admin/asistencias', {'clienteId': cliente_id}, admin)
    comprobar('Registrar primera asistencia', codigo, 201, entrada)
    verificar('Asistencia vinculada al cliente y registrada por el personal',
             entrada['clienteId'] == cliente_id
             and entrada['registradoPorId'] is not None
             and entrada['origen'] == 'RECEPCION')

    codigo, cuerpo = peticion('POST', '/api/admin/asistencias', {'clienteId': cliente_id}, admin)
    comprobar('No permitir dos accesos el mismo dia', codigo, 409, cuerpo)

    codigo, mi_lista = peticion('GET', '/api/cliente/asistencias?pagina=0&tamano=10', token=token)
    comprobar('Cliente consulta sus asistencias', codigo, 200, mi_lista)
    verificar('Historial personal tiene exactamente una entrada',
             mi_lista['totalElements'] == 1
             and mi_lista['content'][0]['id'] == entrada['id'])

    codigo, resumen = peticion('GET', '/api/cliente/asistencias/resumen', token=token)
    comprobar('Cliente consulta resumen', codigo, 200, resumen)
    verificar('Resumen tiene total 1, mes 1 y zona de Ecuador',
             resumen['totalAsistencias'] == 1
             and resumen['asistenciasEsteMes'] == 1
             and resumen['ultimaAsistencia'] is not None
             and resumen['zonaHoraria'] == 'America/Guayaquil')

    codigo, ajeno = peticion('GET', '/api/cliente/asistencias', token=otro_token)
    comprobar('Segundo cliente consulta su historial', codigo, 200, ajeno)
    verificar('Cliente diferente no ve las entradas del primero',
             ajeno['totalElements'] == 0)
    codigo, res_aj = peticion('GET', '/api/cliente/asistencias/resumen', token=otro_token)
    comprobar('Resumen independiente de otro cliente', codigo, 200, res_aj)
    verificar('Total ajeno permanece cero', res_aj['totalAsistencias'] == 0)

    codigo, adm = peticion('GET', f'/api/admin/asistencias?clienteId={cliente_id}&pagina=0&tamano=10',
                          token=admin)
    comprobar('Administrador filtra por cliente', codigo, 200, adm)
    verificar('Filtro recupera exactamente la asistencia registrada',
             adm['totalElements'] == 1 and adm['content'][0]['id'] == entrada['id'])

    hoy = datetime.now(ZoneInfo('America/Guayaquil')).date().isoformat()
    query = urllib.parse.urlencode({'desde': hoy, 'hasta': hoy, 'clienteId': cliente_id})
    codigo, fecha_filtro = peticion('GET', f'/api/admin/asistencias?{query}', token=admin)
    comprobar('Administrador filtra por fecha local', codigo, 200, fecha_filtro)
    verificar('Fecha local incluye el registro', fecha_filtro['totalElements'] == 1)
    codigo, resumen_hoy = peticion('GET', f'/api/admin/asistencias/resumen?fecha={hoy}', token=admin)
    comprobar('Administrador consulta resumen del dia', codigo, 200, resumen_hoy)
    verificar('Resumen contabiliza las entradas sin mostrar datos personales',
             resumen_hoy['ingresosRegistrados'] >= 1 and resumen_hoy['fecha'] == hoy)

    codigo, _ = peticion('GET', '/api/cliente/asistencias')
    comprobar('Acceso sin JWT a historia personal', codigo, 401)
    codigo, _ = peticion('POST', '/api/admin/asistencias', {'clienteId': cliente_id}, token)
    comprobar('Cliente no puede marcar su propia entrada', codigo, 403)
    codigo, _ = peticion('GET', '/api/admin/asistencias', token=token)
    comprobar('Cliente no puede ver asistencia administrativa', codigo, 403)
    codigo, _ = peticion('GET', '/api/cliente/asistencias', token=admin)
    comprobar('Administrador no accede a endpoint personal de cliente', codigo, 403)
    codigo, _ = peticion('POST', '/api/admin/asistencias', {'clienteId': -1}, admin)
    comprobar('ID negativo bloqueado', codigo, 400)
    codigo, _ = peticion('POST', '/api/admin/asistencias', {'clienteId': 999999999}, admin)
    comprobar('Cliente inexistente bloqueado', codigo, 404)
    codigo, _ = peticion('GET', '/api/admin/asistencias?pagina=-1', token=admin)
    comprobar('Paginacion negativa bloqueada', codigo, 400)
    codigo, _ = peticion('GET', '/api/admin/asistencias?tamano=1000', token=admin)
    comprobar('Tamano excesivo bloqueado', codigo, 400)
    codigo, _ = peticion('GET', '/api/admin/asistencias?desde=2026-10-25&hasta=2026-10-20', token=admin)
    comprobar('Rango de fechas invertido bloqueado', codigo, 400)

    # Prueba de concurrencia: el lock de PostgreSQL debe evitar que ambos pedidos
    # confirmen entradas duplicadas aunque haya varias instancias de API.
    compra(plan_id, 'APROBAR', otro_token)
    with ThreadPoolExecutor(max_workers=2) as pool:
        results = list(pool.map(lambda _: peticion('POST', '/api/admin/asistencias',
                                                   {'clienteId': otro_id}, admin)[0], range(2)))
    verificar('Concurrencia: solo una entrada y un conflicto', sorted(results) == [201, 409])
    codigo, historico = peticion('GET', '/api/cliente/asistencias', token=otro_token)
    comprobar('Consultar resultado concurrente', codigo, 200, historico)
    verificar('Concurrencia: solamente una asistencia persistida', historico['totalElements'] == 1)

    codigo, plan_off = peticion('PATCH', f'/api/admin/planes/{plan_id}/estado', {'activo': False}, admin)
    comprobar('Desactivar plan de pruebas al finalizar', codigo, 200, plan_off)
    print('\nPRUEBAS ETAPA 05 COMPLETADAS')
    print('Asistencias de demostracion guardadas en PostgreSQL.')
    print('No se procesaron pagos reales. Los clientes de prueba permanecen como evidencia.')


if __name__ == '__main__':
    try:
        main()
    except (AssertionError, OSError, KeyError, ValueError) as exc:
        print('\nERROR EN PRUEBA:', exc)
        raise SystemExit(1)
