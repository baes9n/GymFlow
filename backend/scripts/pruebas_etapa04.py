#!/usr/bin/env python3
"""GymFlow Etapa 04 — pagos simulados, idempotencia y membresias.

No pide datos bancarios ni imprime JWT. Requiere API :8081 en ejecucion.
Genera registros de prueba persistentes y desactiva los planes al finalizar.
"""
import getpass
import json
import secrets
import sys
import urllib.error
import urllib.request
from datetime import datetime
from decimal import Decimal

BASE = 'http://127.0.0.1:8081'


def req(method, path, payload=None, token=None):
    headers = {'Accept': 'application/json'}
    data = None
    if payload is not None:
        headers['Content-Type'] = 'application/json'
        data = json.dumps(payload).encode()
    if token:
        headers['Authorization'] = 'Bearer ' + token
    r = urllib.request.Request(BASE + path, data=data, headers=headers, method=method)
    try:
        with urllib.request.urlopen(r, timeout=20) as res:
            raw = res.read().decode()
            return res.status, json.loads(raw) if raw else {}
    except urllib.error.HTTPError as e:
        raw = e.read().decode()
        try:
            parsed = json.loads(raw) if raw else {}
        except ValueError:
            parsed = {'error': raw[:200]}
        return e.code, parsed


def check(label, status, expected, body=None):
    good = status == expected
    print(('OK  ' if good else 'ERROR  ') + f'{label}: HTTP {status} (esperado {expected})')
    if not good:
        raise AssertionError(f'{label}: {str(body)[:350]}')


def confirm(label, condition):
    print(('OK  ' if condition else 'ERROR  ') + label)
    if not condition:
        raise AssertionError(label)


def date(value):
    return datetime.fromisoformat(value.replace('Z', '+00:00'))


def main():
    email = input('Correo ADMIN [admin@gymflow.local]: ').strip() or 'admin@gymflow.local'
    password = getpass.getpass('Contrasena ADMIN: ')
    status, login = req('POST', '/api/auth/login', {'correo': email, 'password': password})
    check('Login ADMIN', status, 200, login)
    admin = login['accessToken']
    suffix = secrets.token_hex(5)
    plan_name = 'PlanPago-' + suffix
    plan2_name = 'OtroPago-' + suffix
    plan_a = {'nombre': plan_name, 'descripcion': 'Plan de prueba de cobro simulado',
              'precioUsd': 24.90, 'duracionDias': 30}
    plan_b = {'nombre': plan2_name, 'descripcion': 'Plan alternativo de prueba',
              'precioUsd': 39.90, 'duracionDias': 15}
    status, a = req('POST', '/api/admin/planes', plan_a, admin)
    check('Crear plan compra', status, 201, a)
    id_a = a['id']
    status, b = req('POST', '/api/admin/planes', plan_b, admin)
    check('Crear plan alternativo', status, 201, b)
    id_b = b['id']
    email_cliente = f'compras.{suffix}@gymflow.local'
    pw_cliente = secrets.token_urlsafe(20)
    status, cliente = req('POST', '/api/auth/registro', {
        'nombre': 'Cliente', 'apellido': 'Compras',
        'correo': email_cliente, 'password': pw_cliente})
    check('Crear cliente', status, 201, cliente)
    client_id = cliente['id']
    status, res = req('POST', '/api/auth/login',
                      {'correo': email_cliente, 'password': pw_cliente})
    check('Login CLIENTE', status, 200, res)
    token = res['accessToken']

    def purchase(plan, scenario, key=None):
        return {'planId': plan, 'escenario': scenario,
                'claveIdempotencia': key or 'gym04_' + secrets.token_hex(16)}

    status, mine = req('GET', '/api/cliente/membresia', token=token)
    check('Consultar membresia antes de compra', status, 200, mine)
    confirm('Sin membresia antes del pago', not mine['tieneMembresia'])

    reject = purchase(id_a, 'RECHAZAR')
    status, denied = req('POST', '/api/cliente/pagos/simular', reject, token)
    check('Pago simulado rechazado (se registra)', status, 201, denied)
    confirm('Rechazo sin alta de membresia', denied['pago']['estado'] == 'RECHAZADO'
            and denied['membresia'] is None and denied['pago']['membresiaId'] is None)
    status, mine = req('GET', '/api/cliente/membresia', token=token)
    check('Consultar sin membresia tras rechazo', status, 200, mine)
    confirm('Rechazo no activa la membresia', mine['tieneMembresia'] is False)

    status, dup = req('POST', '/api/cliente/pagos/simular', reject, token)
    check('Repetir rechazo idempotente', status, 200, dup)
    confirm('No se duplica pago rechazado', dup['reutilizada']
            and dup['pago']['id'] == denied['pago']['id'])

    payment = purchase(id_a, 'APROBAR')
    status, approved = req('POST', '/api/cliente/pagos/simular', payment, token)
    check('Pago simulado aprobado', status, 201, approved)
    receipt = approved['pago']
    membership = approved['membresia']
    confirm('Monto USD correcto y marcado SIMULADO',
            Decimal(str(receipt['importeUsd'])) == Decimal('24.90')
            and receipt['entorno'] == 'SIMULADO' and receipt['estado'] == 'APROBADO')
    confirm('Membresia activa vinculada al pago',
            membership is not None and membership['estado'] == 'ACTIVA'
            and membership['id'] == receipt['membresiaId']
            and membership['clienteId'] == client_id)
    initial_expiry = date(membership['venceEn'])

    status, again = req('POST', '/api/cliente/pagos/simular', payment, token)
    check('Repeticion aprobada idempotente', status, 200, again)
    # Los tres controles se muestran por separado para identificar la causa
    # exacta si una regresion vuelve a romper la idempotencia.
    confirm('Reintento identificado como reutilizado', again['reutilizada'])
    confirm('Reintento conserva ID del mismo pago', again['pago']['id'] == receipt['id'])
    expiry_retried = date(again['membresia']['venceEn'])
    if expiry_retried != initial_expiry:
        print('DIAGNOSTICO: venceEn primera respuesta =', membership['venceEn'])
        print('DIAGNOSTICO: venceEn al repetir        =', again['membresia']['venceEn'])
        print('DIAGNOSTICO: diferencia en microsegundos =',
              (expiry_retried - initial_expiry).total_seconds() * 1000000)
    confirm('No se cobra dos veces ni se renueva dos veces',
            expiry_retried == initial_expiry)

    status, _ = req('POST', '/api/cliente/pagos/simular',
                    {**payment, 'escenario': 'RECHAZAR'}, token)
    check('Clave reutilizada con diferente operacion bloqueada', status, 409)
    status, _ = req('POST', '/api/cliente/pagos/simular', purchase(id_b, 'APROBAR'), token)
    check('Cambio de plan con membresia vigente bloqueado', status, 409)

    status, renewed = req('POST', '/api/cliente/pagos/simular', purchase(id_a, 'APROBAR'), token)
    check('Renovacion aprobada', status, 201, renewed)
    next_expiry = date(renewed['membresia']['venceEn'])
    confirm('Renovacion conserva id y suma exactamente 30 dias',
            renewed['membresia']['id'] == membership['id']
            and (next_expiry - initial_expiry).days == 30
            and (next_expiry - initial_expiry).total_seconds() == 30 * 86400)

    status, mine = req('GET', '/api/cliente/membresia', token=token)
    check('Cliente consulta membresia renovada', status, 200, mine)
    confirm('Vencimiento actualizado', date(mine['membresia']['venceEn']) == next_expiry)

    status, history = req('GET', '/api/cliente/pagos?pagina=0&tamano=10', token=token)
    check('Historial personal de pagos', status, 200, history)
    confirm('Historial contiene tres intentos distintos', history['totalElements'] == 3)
    confirm('Un rechazo y dos aprobaciones registrados',
            sum(item['estado'] == 'RECHAZADO' for item in history['content']) == 1
            and sum(item['estado'] == 'APROBADO' for item in history['content']) == 2)

    status, detail = req('GET', f'/api/cliente/pagos/{receipt["id"]}', token=token)
    check('Consultar pago propio', status, 200, detail)
    confirm('Referencia de pago coincide', detail['referencia'] == receipt['referencia'])
    status, doc = req('GET', f'/api/cliente/pagos/{receipt["id"]}/comprobante', token=token)
    check('Comprobante de simulacion aprobado', status, 200, doc)
    confirm('Comprobante especifica que es demostrativo',
            doc['tipo'] == 'CONSTANCIA_SIMULADA' and 'SIN VALIDEZ' in doc['leyenda'])
    status, _ = req('GET', f'/api/cliente/pagos/{denied["pago"]["id"]}/comprobante', token=token)
    check('Rechazo sin comprobante de pago', status, 409)

    # Otro cliente no puede consultar pagos ajenos.
    second_email = f'compras.otro.{suffix}@gymflow.local'
    second_password = secrets.token_urlsafe(20)
    status, _ = req('POST', '/api/auth/registro', {
        'nombre': 'Otro', 'apellido': 'Cliente',
        'correo': second_email, 'password': second_password})
    check('Crear segundo cliente', status, 201)
    status, second = req('POST', '/api/auth/login',
                         {'correo': second_email, 'password': second_password})
    check('Login segundo cliente', status, 200, second)
    token2 = second['accessToken']
    status, _ = req('GET', f'/api/cliente/pagos/{receipt["id"]}', token=token2)
    check('Pago ajeno oculto', status, 404)
    status, _ = req('POST', '/api/cliente/pagos/simular', payment, token2)
    check('Clave de idempotencia de otro cliente bloqueada', status, 409)

    status, adm = req('GET', f'/api/admin/pagos?clienteId={client_id}', token=admin)
    check('Administracion consulta pagos de cliente', status, 200, adm)
    confirm('Administracion encuentra tres intentos', adm['totalElements'] == 3)
    status, _ = req('GET', '/api/admin/pagos', token=token)
    check('Cliente no accede a pagos administrativos', status, 403)
    status, _ = req('POST', '/api/cliente/pagos/simular', purchase(id_a, 'APROBAR'))
    check('Checkout requiere JWT', status, 401)
    status, _ = req('POST', '/api/cliente/pagos/simular', purchase(id_a, 'APROBAR'), admin)
    check('Admin no puede pagar como cliente', status, 403)
    status, _ = req('POST', '/api/cliente/pagos/simular',
                    {'planId': id_a, 'escenario': 'APROBAR', 'claveIdempotencia': 'corta'}, token)
    check('Idempotencia invalida bloqueada', status, 400)
    status, _ = req('POST', '/api/cliente/pagos/simular',
                    {'planId': id_a, 'escenario': 'DESCONOCIDO', 'claveIdempotencia': 'gym04_' + secrets.token_hex(16)}, token)
    check('Escenario desconocido bloqueado', status, 400)
    status, _ = req('GET', '/api/cliente/pagos?tamano=500', token=token)
    check('Paginacion invalida bloqueada', status, 400)

    # Precio nuevo no altera el importe historico del pago anterior.
    status, _ = req('PUT', f'/api/admin/planes/{id_a}',
                    {**plan_a, 'precioUsd': 29.90}, admin)
    check('Actualizar precio de plan', status, 200)
    status, old = req('GET', f'/api/cliente/pagos/{receipt["id"]}', token=token)
    check('Consultar importe historico', status, 200, old)
    confirm('Importe de compra historica permanece inalterado',
            Decimal(str(old['importeUsd'])) == Decimal('24.90'))

    for plan_id in (id_a, id_b):
        status, _ = req('PATCH', f'/api/admin/planes/{plan_id}/estado',
                        {'activo': False}, admin)
        check('Desactivar plan de prueba', status, 200)
    status, _ = req('POST', '/api/cliente/pagos/simular', purchase(id_a, 'APROBAR'), token)
    check('Compra de plan inactivo bloqueada', status, 409)
    status, dup = req('POST', '/api/cliente/pagos/simular', payment, token)
    check('Reintento original sigue siendo idempotente con plan inactivo', status, 200, dup)
    confirm('Reintento inactivo no renueva', dup['pago']['id'] == receipt['id'])

    print('\nPRUEBAS ETAPA 04 COMPLETADAS')
    print('Pagos y membresia DEMO conservados en PostgreSQL como evidencia.')
    print('Referencia de pago de ejemplo:', receipt['referencia'])
    print('No se procesaron tarjetas ni dinero real.')


if __name__ == '__main__':
    try:
        main()
    except (OSError, ValueError, KeyError, AssertionError) as exc:
        print('ERROR EN PRUEBA:', exc)
        sys.exit(1)
