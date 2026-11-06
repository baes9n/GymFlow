import { AccessCredential, AccessTerminal, CreatedTerminal, AccessResult } from '../core/access.models';
import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { EMPTY, expand, reduce } from 'rxjs';
import { GymAccess, MembershipClient, SessionDetail, ExerciseDeviation, Page, Plan, Quote, FoodPlan, FoodMeal, PremiumAttention, MyMembership, Checkout, Payment, CashSummary, Receipt, User, BusinessProfile, BillingProfile, Attendance, AttendanceSummary, Exercise, Routine, Assignment, Session, BodyMeasure, TrainerRelation, ExerciseProgressPoint, RoutineExerciseDraft } from '../core/models';
@Injectable({ providedIn: 'root' })
export class ApiService {
    private http = inject(HttpClient);
    myProfile(x:{nombre:string;apellido:string;fechaNacimiento:string|null;telefono:string;tipoDocumento:string|null;numeroDocumento:string|null;provincia:string|null;ciudad:string|null;direccion:string|null}){
      return this.http.put<User>('/api/perfil',x); }
    profilePhoto(file:File){const fd=new FormData();fd.append('archivo',file);return this.http.put<User>('/api/perfil/foto',fd);}
    removePhoto(){return this.http.delete<User>('/api/perfil/foto');}
    changePassword(actual:string,nueva:string){return this.http.put<void>('/api/perfil/password',{actual,nueva});}
    requestEmail(password:string,nuevoCorreo:string){return this.http.post<{mensaje:string}>('/api/perfil/correo',{password,nuevoCorreo});}
    confirmEmail(token:string){return this.http.post<{mensaje:string}>('/api/auth/correo/confirmar',{token});}
    myFoodPlans(){return this.http.get<FoodPlan[]>('/api/cliente/alimentacion');}
    trainerFoodPlans(id:number){return this.http.get<FoodPlan[]>(`/api/entrenador/clientes/${id}/alimentacion`);}
    updateFoodPlan(clientId:number,planId:number,payload:{titulo:string;objetivo:string;indicaciones:string;comidas:FoodMeal[]}){
      return this.http.put<FoodPlan>(`/api/entrenador/clientes/${clientId}/alimentacion/${planId}`,payload);
    }
    deleteFoodPlan(clientId:number,planId:number){
      return this.http.delete<void>(`/api/entrenador/clientes/${clientId}/alimentacion/${planId}`);
    }
    publishFoodPlan(id:number,payload:{titulo:string;objetivo:string;indicaciones:string;comidas:FoodMeal[]}){
     return this.http.post<FoodPlan>(`/api/entrenador/clientes/${id}/alimentacion`,payload);}

    tiers(){return this.http.get<Plan[]>('/api/public/planes/niveles');}
    oldPlans(pagina:number,buscar:string){return this.http.get<Page<Plan>>('/api/admin/planes/anteriores',{params:{pagina,tamano:20,buscar}});}
    adminTiers(){return this.http.get<Plan[]>('/api/admin/planes/niveles');}
    publicPlans() { return this.http.get<Page<Plan>>('/api/public/planes'); }
    quote(planId:number,meses:number){return this.http.get<Quote>(`/api/public/planes/${planId}/cotizacion`,{params:{meses}});}
    adminPlans() { return this.http.get<Page<Plan>>('/api/admin/planes', { params: { pagina: 0, tamano: 50 } }); }
    createPlan(x: {
        nombre: string;
        descripcion: string;
        precioUsd: number;
        duracionDias: number;
    }) { return this.http.post<Plan>('/api/admin/planes', x); }
    updatePlan(id: number, x: {
        nombre: string;
        descripcion: string;
        precioUsd: number;
        duracionDias: number;
    }) { return this.http.put<Plan>(`/api/admin/planes/${id}`, x); }
    togglePlan(id: number, activo: boolean) { return this.http.patch<Plan>(`/api/admin/planes/${id}/estado`, { activo }); }
    activeMembers(pagina=0,nivel='',buscar=''){
      return this.http.get<Page<MembershipClient>>('/api/admin/membresias/vigentes',
        {params:{pagina,tamano:15,nivel,buscar}});
    }
    membershipSummary(){return this.http.get<Record<'BASIC'|'PLUS'|'PREMIUM'|'LEGACY',number>>('/api/admin/membresias/resumen');}
    quoteChange(planId:number,periodoMeses:number,modalidadCambio:'SOLO_RESTANTE'|'EXTENDER'){
      return this.http.get<import('../core/models').ChangeQuote>('/api/cliente/pagos/cotizar',{params:{planId,periodoMeses,modalidadCambio}});
    }
    quoteCash(clienteId:number,planId:number,periodoMeses:number,modalidadCambio:'SOLO_RESTANTE'|'EXTENDER'){
      return this.http.get<import('../core/models').ChangeQuote>('/api/admin/pagos/cotizar',{params:{clienteId,planId,periodoMeses,modalidadCambio}});
    }
    membership() { return this.http.get<MyMembership>('/api/cliente/membresia'); }
    checkout(planId: number, escenario: 'APROBAR' | 'RECHAZAR', claveIdempotencia: string) { return this.http.post<Checkout>('/api/cliente/pagos/simular', { planId, escenario, claveIdempotencia }); }
 checkoutCard(payload:{planId:number;periodoMeses?:number;modalidadCambio?:'SOLO_RESTANTE'|'EXTENDER';importeEsperadoUsd?:number;numeroPrueba:string;titular:string;vencimientoMes:number;vencimientoAnio:number;cvvPrueba:string;claveIdempotencia:string}){return this.http.post<Checkout>('/api/cliente/pagos/tarjeta-prueba',payload);}
 collectCash(payload:{clienteId:number;planId:number;periodoMeses?:number;modalidadCambio?:'SOLO_RESTANTE'|'EXTENDER';importeEsperadoUsd?:number;recibidoUsd:number;observacion:string;modoPrueba:boolean;claveIdempotencia:string}){return this.http.post<Checkout>('/api/admin/pagos/efectivo',payload);}
 adminPayments(pagina=0,clienteId?:number){let params=new HttpParams().set('pagina',pagina).set('tamano',20);if(clienteId)params=params.set('clienteId',clienteId);return this.http.get<Page<Payment>>('/api/admin/pagos',{params});}
 adminCashSummary(){return this.http.get<CashSummary>('/api/admin/pagos/resumen');}
 adminReceipt(id:number){return this.http.get<Receipt>(`/api/admin/pagos/${id}/comprobante`);}
 myReceipt(id:number){return this.http.get<Receipt>(`/api/cliente/pagos/${id}/comprobante`);}
    payments() { return this.http.get<Page<Payment>>('/api/cliente/pagos', { params: { tamano: 20 } }); }
    business(){return this.http.get<BusinessProfile>('/api/admin/negocio');}
    saveBusiness(x:BusinessProfile){return this.http.put<BusinessProfile>('/api/admin/negocio',x);}
    updateBilling(id:number,x:BillingProfile){return this.http.put<User>(`/api/admin/usuarios/${id}/datos`,x);}
    saveMyBilling(x:BillingProfile){return this.http.put<User>('/api/cliente/perfil',x);}
    users() { return this.http.get<User[]>('/api/admin/usuarios'); }
    createUser(x: {
        nombre: string;
        apellido: string;
        correo: string;
        password: string;
        rol: 'ENTRENADOR' | 'CLIENTE';
        telefono: string;
        fechaNacimiento?:string;
        tipoDocumento?:string; numeroDocumento?:string; provincia?:string; ciudad?:string; direccion?:string;
    }) { return this.http.post<User>('/api/admin/usuarios', x); }
    toggleUser(id: number, estado: 'ACTIVO' | 'INACTIVO') { return this.http.patch<User>(`/api/admin/usuarios/${id}/estado`, { estado }); }
    attend(clienteId: number) { return this.http.post<Attendance>('/api/admin/asistencias', { clienteId }); }
    adminAttendance() { return this.http.get<Page<Attendance>>('/api/admin/asistencias'); }
    adminAttendanceSummary() { return this.http.get<{
        fecha: string;
        ingresosRegistrados: number;
        zonaHoraria: string;
    }>('/api/admin/asistencias/resumen'); }
    myAttendance() { return this.http.get<Page<Attendance>>('/api/cliente/asistencias'); }
    myAttendanceSummary() { return this.http.get<AttendanceSummary>('/api/cliente/asistencias/resumen'); }
    private allPages<T>(path: string, extra: Record<string,string> = {}) {
      const fetch = (pagina: number) => this.http.get<Page<T>>(path, { params: { ...extra, pagina, tamano: 50 } });
      return fetch(0).pipe(
        expand(page => page.number + 1 < page.totalPages ? fetch(page.number + 1) : EMPTY),
        reduce((acc: T[], page) => acc.concat(page.content), [] as T[])
      );
    }
    allTrainerClients() { return this.allPages<TrainerRelation>('/api/entrenador/clientes'); }
    allTrainerRoutines() { return this.allPages<Routine>('/api/entrenador/rutinas'); }
    allTrainerExercises() { return this.allPages<Exercise>('/api/entrenador/ejercicios'); }
    trainerClients() { return this.http.get<Page<TrainerRelation>>('/api/entrenador/clientes', { params: { pagina: 0, tamano: 50 } }); }
    trainerRoutines() { return this.http.get<Page<Routine>>('/api/entrenador/rutinas', { params: { pagina: 0, tamano: 50 } }); }
    exercises() { return this.http.get<Page<Exercise>>('/api/entrenador/ejercicios', { params: { pagina: 0, tamano: 50 } }); }
    createExercise(x: {
        nombre: string;
        descripcion: string;
        grupoMuscular: string;
        equipo: string;
    }) { return this.http.post<Exercise>('/api/entrenador/ejercicios', x); }
    createRoutine(x: {
        nombre: string;
        descripcion: string;
        ejercicios: (RoutineExerciseDraft & {
            orden: number;
        })[];
    }) { return this.http.post<Routine>('/api/entrenador/rutinas', x); }
    updateRoutine(id:number,x:{nombre:string;descripcion:string;ejercicios:(RoutineExerciseDraft & {orden:number})[]}){
      return this.http.put<Routine>(`/api/entrenador/rutinas/${id}`,x);
    }
    // Archivar conserva siempre la rutina y su historial.
    archiveRoutine(id:number){return this.http.patch<Routine>(`/api/entrenador/rutinas/${id}/archivar`,{});}
    reactivateRoutine(id:number){return this.http.patch<Routine>(`/api/entrenador/rutinas/${id}/reactivar`,{});}
    // Compatibilidad con código antiguo. El backend también trata DELETE como archivado.
    deleteRoutine(id:number){return this.http.delete<void>(`/api/entrenador/rutinas/${id}`);}
    adminTrainerClients(entrenadorId: number) { return this.http.get<Page<TrainerRelation>>(`/api/admin/entrenadores/${entrenadorId}/clientes`, { params: { pagina: 0, tamano: 50 } }); }
    linkTrainerClient(entrenadorId: number, clienteId: number) { return this.http.post<TrainerRelation>(`/api/admin/entrenadores/${entrenadorId}/clientes/${clienteId}`, {}); }
    unlinkTrainerClient(entrenadorId: number, clienteId: number) { return this.http.delete<TrainerRelation>(`/api/admin/entrenadores/${entrenadorId}/clientes/${clienteId}`); }
    trainerClientSessions(clienteId: number,pagina=0) { return this.http.get<Page<Session>>(`/api/entrenador/clientes/${clienteId}/sesiones`, { params: { pagina, tamano: 15 } }); }
    trainerExerciseProgress(clienteId: number, ejercicioId: number) { return this.http.get<ExerciseProgressPoint[]>(`/api/entrenador/clientes/${clienteId}/progreso/ejercicios/${ejercicioId}`, { params: { limite: 50 } }); }
    assignRoutine(id: number, clienteId: number) { return this.http.post<Assignment>(`/api/entrenador/rutinas/${id}/asignaciones`, { clienteId }); }
    // Incluye asignaciones activas y canceladas, para consultar el historial sin borrarlo.
    trainerRoutineAssignments(rutinaId:number) {
      return this.allPages<Assignment>(`/api/entrenador/rutinas/${rutinaId}/asignaciones`);
    }
    cancelRoutineAssignment(rutinaId:number,asignacionId:number){
      return this.http.patch<Assignment>(`/api/entrenador/rutinas/${rutinaId}/asignaciones/${asignacionId}/cancelar`,{});
    }

    myRoutines() { return this.http.get<Page<Assignment>>('/api/cliente/rutinas', {params:{pagina:0,tamano:50}}); }
    trainingAccess(){return this.http.get<GymAccess>('/api/cliente/entrenamientos/acceso');}
    mySessionDetail(id:number){return this.http.get<SessionDetail>(`/api/cliente/entrenamientos/sesiones/${id}/detalle`);}
    trainerSessionDetail(clienteId:number,id:number){return this.http.get<SessionDetail>(`/api/entrenador/clientes/${clienteId}/sesiones/${id}/detalle`);}
    updateExerciseVideo(id:number,videoUrl:string){return this.http.patch<Exercise>(`/api/entrenador/ejercicios/${id}/video`,{videoUrl});}
    workoutSessions(pagina=0) { return this.http.get<Page<Session>>('/api/cliente/entrenamientos/sesiones',{params:{pagina,tamano:15}}); }
    workoutSummary() { return this.http.get<{
        sesionesCompletadas: number;
        sesionesEnCurso: number;
    }>('/api/cliente/entrenamientos/resumen'); }
    beginSession(asignacionRutinaId: number) { return this.http.post<Session>('/api/cliente/entrenamientos/sesiones', { asignacionRutinaId }); }
    addSet(sesionId: number, x: {
        rutinaEjercicioId: number;
        numeroSerie: number;
        repeticiones: number;
        cargaKg: number;
    }) { return this.http.post(`/api/cliente/entrenamientos/sesiones/${sesionId}/series`, x); }
    finishPlannedSession(id: number, ejerciciosOmitidosIds: number[], observacionesEjercicios: ExerciseDeviation[] = []) {
        return this.http.patch<Session>(`/api/cliente/entrenamientos/sesiones/${id}/finalizar-plan`,
          { confirmaRealizacion: true, ejerciciosOmitidosIds, observacionesEjercicios });
    }
    finishSession(id: number) { return this.http.patch<Session>(`/api/cliente/entrenamientos/sesiones/${id}/finalizar`, { notas: '' }); }
    cancelSession(id: number) { return this.http.patch<Session>(`/api/cliente/entrenamientos/sesiones/${id}/cancelar`, {}); }
    bodyMeasures() { return this.http.get<Page<BodyMeasure>>('/api/cliente/progreso/medidas'); }
    createMeasure(x: {
        pesoKg: number | null;
        alturaCm: number | null;
        cinturaCm: number | null;
        observacion: string;
    }) { return this.http.post<BodyMeasure>('/api/cliente/progreso/medidas', x); }
    exerciseProgress(id: number) { return this.http.get<{
        fecha: string;
        cargaKg: number;
        repeticiones: number;
    }[]>(`/api/cliente/progreso/ejercicios/${id}`); }
    myPremium(){return this.http.get<PremiumAttention[]>('/api/cliente/premium');}
    trainerTier(clienteId:number){return this.http.get<{nivel:string}>(`/api/entrenador/clientes/${clienteId}/premium/beneficios`);}
    trainerPremium(clienteId:number){return this.http.get<PremiumAttention[]>(`/api/entrenador/clientes/${clienteId}/premium`);}
    addEvaluation(clienteId:number,notas:string){return this.http.post<PremiumAttention>(`/api/entrenador/clientes/${clienteId}/premium/evaluaciones`,{notas});}
    bookPersonal(clienteId:number,fecha:string,notas:string){return this.http.post<PremiumAttention>(`/api/entrenador/clientes/${clienteId}/premium/sesiones`,{fecha,notas});}
    completePersonal(clienteId:number,id:number){return this.http.patch<PremiumAttention>(`/api/entrenador/clientes/${clienteId}/premium/sesiones/${id}/completar`,{});}
    cancelPersonal(clienteId:number,id:number){return this.http.patch<PremiumAttention>(`/api/entrenador/clientes/${clienteId}/premium/sesiones/${id}/cancelar`,{});}
    issueQr(){ return this.http.post<AccessCredential>('/api/cliente/acceso/qr',{}); }
    terminals(){return this.http.get<AccessTerminal[]>('/api/admin/acceso/terminales');}
    createTerminal(nombre:string){return this.http.post<CreatedTerminal>('/api/admin/acceso/terminales',{nombre});}
    revokeTerminal(id:number){return this.http.patch<AccessTerminal>(`/api/admin/acceso/terminales/${id}/revocar`,{});}
    scanQr(codigo:string,terminalKey:string){return this.http.post<AccessResult>('/api/acceso/registrar',{codigo},{headers:{'X-Terminal-Key':terminalKey}});}
}
