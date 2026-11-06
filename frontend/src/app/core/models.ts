export type Role = 'ADMIN' | 'ENTRENADOR' | 'CLIENTE';
export interface User {
    id: number;
    nombre: string;
    apellido: string;
    correo: string;
    rol: Role;
    estado: string;
    telefono: string | null;
    tipoDocumento: 'CEDULA'|'RUC'|'PASAPORTE'|null;
    numeroDocumento: string|null;
    provincia: string|null;
    ciudad: string|null;
    direccion: string|null;
    fotoUrl: string|null;
    fechaNacimiento: string|null;
    correoVerificado: boolean;
}
export interface LoginResponse {
    accessToken: string;
    tokenType: string;
    expiresIn: number;
    usuario: User;
}
export interface Page<T> {
    content: T[];
    totalElements: number;
    totalPages: number;
    number: number;
    size: number;
}
export type Tier = 'BASIC' | 'PLUS' | 'PREMIUM' | 'LEGACY';
export type MembershipChangeMode = 'SOLO_RESTANTE' | 'EXTENDER';
export interface ChangeQuote {
 planId:number;tipoOperacion:'ALTA'|'RENOVACION'|'MEJORA';modalidadCambio:MembershipChangeMode;
 mesesAdicionales:number;diasRestantes:number;diasAdicionales:number;
 costoNuevoPeriodoRestanteUsd:number;creditoAnteriorUsd:number;diferenciaMejoraUsd:number;
 periodoAdicionalUsd:number;totalUsd:number;venceAntes:string|null;venceDespues:string;creditoEstimado:boolean;
}
export interface Quote {planId:number;nivel:Tier;meses:number;dias:number;precioBaseUsd:number;descuentoPorcentaje:number;totalUsd:number;}
export interface PremiumAttention {id:number;clienteId:number;entrenadorId:number;entrenadorNombre:string;tipo:'EVALUACION'|'SESION_PERSONAL';estado:string;fecha:string;notas:string;}
export interface Plan {
    id: number;
    nombre: string;
    descripcion: string | null;
    nivel: Tier;
    precioUsd: number;
    duracionDias: number;
    activo: boolean;
    creadoEn: string;
    actualizadoEn: string;
}
export interface Membership {
    nivelContratado: Tier;
    id: number;
    clienteId: number;
    planId: number;
    planNombre: string;
    estado: string;
    inicioEn: string;
    venceEn: string;
}
export interface MyMembership {
    tieneMembresia: boolean;
    membresia: Membership | null;
}
/** Respuesta de PagoResponse.java. Incluye los pagos antiguos y las operaciones de caja. */
export interface Payment {
    id: number;
    clienteId: number;
    planId: number;
    planNombre: string;
    membresiaId: number | null;
    referencia: string;
    importeUsd: number;
    estado: string;
    escenario: string;
    entorno: string;
    creadoEn: string;
    procesadoEn: string;
    metodoPago: 'SIMULADOR_LEGACY' | 'TARJETA_PRUEBA' | 'EFECTIVO';
    periodoMeses: number;
    diasContratados: number;
    nivelSnapshot: Tier;
    tipoOperacion?:'ALTA'|'RENOVACION'|'MEJORA';
    modalidadCambio?:MembershipChangeMode;
    creditoAplicadoUsd?:number;
    costoMejoraUsd?:number;
    costoExtensionUsd?:number;
    venceAntes?:string|null;
    venceDespues?:string|null;
    tarjetaUltimos4: string | null;
    cajeroId: number | null;
    recibidoUsd: number | null;
    cambioUsd: number | null;
    observacion: string | null;
}
export interface Checkout {
    reutilizada: boolean;
    pago: Payment;
    membresia: Membership | null;
}
export interface Attendance {
    id: number;
    clienteId: number;
    fechaHora: string;
    origen: string;
    registradoPorId: number | null;
    terminalId?: number | null;
}
export interface AttendanceSummary {
    totalAsistencias: number;
    asistenciasEsteMes: number;
    ultimaAsistencia: string | null;
    zonaHoraria: string;
}
export interface Exercise {
    id: number;
    nombre: string;
    descripcion: string;
    grupoMuscular: string;
    equipo: string;
    activo: boolean;
    creadoPorId?: number | null;
    videoUrl?: string | null;
}
export interface RoutineExercise {
    id: number;
    ejercicioId: number;
    nombreEjercicio: string;
    videoUrl?: string | null;
    orden: number;
    seriesObjetivo: number;
    repsObjetivo: number;
    descansoSeg: number;
    cargaObjetivoKg: number | null;
    notas: string | null;
}
export interface Routine {
    id: number;
    entrenadorId: number;
    nombre: string;
    descripcion: string;
    activa: boolean;
    ejercicios: RoutineExercise[];
}
export interface Assignment {
    id: number;
    clienteId: number;
    entrenadorId: number;
    estado: string;
    rutina: Routine;
    asignadaEn: string;
}
export interface Session {
    id: number;
    clienteId: number;
    asignacionRutinaId: number;
    rutinaId: number;
    nombreRutina: string;
    estado: string;
    iniciadaEn: string;
    finalizadaEn: string | null;
    modoRegistro?: 'MANUAL' | 'PLAN_CONFIRMADO';
    notas?: string|null;
    series: WorkoutSet[];
}
export interface WorkoutSet {
    id: number;
    rutinaEjercicioId: number;
    numeroSerie: number;
    repeticiones: number;
    cargaKg: number;
}
export interface BodyMeasure {
    id: number;
    pesoKg: number | null;
    alturaCm: number | null;
    cinturaCm: number | null;
    observacion: string | null;
    registradaEn: string;
}
export function apiError(err: unknown): string { const e = err as {
    error?: {
        message?: string;
    };
    status?: number;
}; if (e?.status === 0)
    return 'No pudimos conectar con el servicio. Inténtalo de nuevo en unos momentos.'; return e?.error?.message || 'No se pudo completar la operación. Revisa los datos e inténtalo de nuevo.'; }
export interface TrainerRelation {
    id: number;
    entrenadorId: number;
    clienteId: number;
    activo: boolean;
    asignadoEn: string;
    desasignadoEn: string | null;
    clienteNombre: string;
    clienteApellido: string;
    clienteCorreo: string;
    clienteFotoUrl: string|null;
    entrenadorNombre: string;
}
export interface ExerciseProgressPoint {
    fecha: string;
    cargaKg: number;
    repeticiones: number;
}
export interface RoutineExerciseDraft {
    ejercicioId: number;
    seriesObjetivo: number;
    repsObjetivo: number;
    descansoSeg: number;
    cargaObjetivoKg: number;
    notas: string;
}

export interface CashSummary { fecha:string;totalPagosAprobados:number;pagosEfectivo:number;pagosTarjetaPrueba:number;totalEfectivoUsd:number;totalTarjetaPruebaUsd:number;totalGeneralUsd:number; }
export interface Receipt {tipo:string;leyenda:string;referencia:string;pagoId:number;clienteId:number;planId:number;planNombre:string;importeUsd:number;moneda:string;resultado:string;procesadoEn:string;metodoPago:string;tarjetaUltimos4?:string|null;cajeroId?:number|null;recibidoUsd?:number|null;cambioUsd?:number|null;
 compradorNombre:string;compradorDocumento:string|null;compradorDireccion:string|null;compradorCiudad:string|null;
 emisorNombre:string;emisorRazonSocial:string|null;emisorRuc:string|null;emisorDireccion:string|null;
 emisorCiudad:string|null;emisorTelefono:string|null;emisorCorreo:string|null;
 concepto:string;datosHistoricos:boolean;cajeroNombre:string|null;}

export interface BusinessProfile {nombreComercial:string;razonSocial:string|null;ruc:string|null;direccion:string|null;provincia:string|null;ciudad:string|null;telefono:string|null;correo:string|null;}
export interface BillingProfile {tipoDocumento:'CEDULA'|'RUC'|'PASAPORTE'|null;numeroDocumento:string|null;provincia:string|null;ciudad:string|null;direccion:string|null;telefono:string|null;}

export interface FoodMeal {id?:number;dia:number;momento:'DESAYUNO'|'ALMUERZO'|'CENA'|'REFRIGERIO';descripcion:string;}
export interface FoodPlan {id:number;clienteId:number;entrenadorId:number;entrenadorNombre:string;titulo:string;objetivo:string;indicaciones:string|null;activo:boolean;creadoEn:string;comidas:FoodMeal[];}

export interface GymAccess { permitido:boolean; ultimoIngreso:string|null; validoHasta:string|null; mensaje:string; }
export interface MembershipClient { clienteId:number;nombre:string;apellido:string;correo:string;nivel:string;plan:string;estado:string;venceEn:string; }
export interface SessionExerciseDetail {
  rutinaEjercicioId:number;ejercicioId:number;ejercicio:string;orden:number;
  seriesObjetivo:number;repsObjetivo:number;cargaObjetivoKg:number|null;descansoSeg:number;
  indicaciones:string|null;videoUrl:string|null;segunPlan:boolean;seriesRegistradas:number;observacion:string|null;
}
export interface SessionDetail {sesion:Session;ejercicios:SessionExerciseDetail[];}
export interface ExerciseDeviation {rutinaEjercicioId:number;nota:string;}
