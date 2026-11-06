import { ModalFocus } from '../shared/modal-focus';
import { Component, OnInit, inject, signal, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { VideoReference } from '../shared/video-reference';
import { SearchPicker, SearchOption } from '../shared/search-picker';
import { forkJoin } from 'rxjs';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import { GymAccess, Exercise, Routine, Assignment, Session, TrainerRelation, RoutineExerciseDraft, apiError } from '../core/models';
function blankItem(): RoutineExerciseDraft {
    return { ejercicioId: 0, seriesObjetivo: 3, repsObjetivo: 12, descansoSeg: 60, cargaObjetivoKg: 0, notas: '' };
}
@Component({ standalone: true, imports: [CommonModule, FormsModule, SearchPicker, VideoReference, RouterLink, ModalFocus], templateUrl: './sport.html' })
export class Sport implements OnInit {
    @HostListener('document:keydown.escape')
    dismissDialog() { if (!this.saving() && !this.quickExerciseSaving()) {
        if (this.quickExerciseRow) { this.quickExerciseRow = null; return; }
        this.showRoutine = false;
        this.showExercise = false;
    } }
    auth = inject(AuthService);
    private router = inject(Router);
    private route = inject(ActivatedRoute);
    private api = inject(ApiService);
    routines = signal<Routine[]>([]);
    assignments = signal<Assignment[]>([]);
    exercises = signal<Exercise[]>([]);
    students = signal<TrainerRelation[]>([]);
    sessions = signal<Session[]>([]);
    access = signal<GymAccess|null>(null);
    editingVideo: Exercise|null=null;
    videoInput='';
    notice = signal('');
    error = signal('');
    saving = signal(false);
    loading = signal(true);
    assigningId = signal<number | null>(null);
    routineAssignments = signal<Assignment[]>([]);
    routineAssignmentsLoading = signal(false);
    cancellingAssignmentId = signal<number|null>(null);
    showPreviousAssignments = false;
    private assignmentRequestNumber = 0;
    get activeRoutineAssignments() { return this.routineAssignments().filter(a => a.estado === 'ACTIVA'); }
    get pastRoutineAssignments() { return this.routineAssignments().filter(a => a.estado !== 'ACTIVA'); }
    studentFor(clientId:number) { return this.students().find(s=>s.clienteId===clientId); }
    loadRoutineAssignments(rutinaId:number|null) {
        const requestNumber=++this.assignmentRequestNumber;
        this.routineAssignments.set([]);
        if (rutinaId===null || this.auth.role() !== 'ENTRENADOR') {
            this.routineAssignmentsLoading.set(false);
            return;
        }
        this.routineAssignmentsLoading.set(true);
        this.api.trainerRoutineAssignments(rutinaId).subscribe({
            next: list => {
                if(this.selectedRoutineId!==rutinaId || requestNumber!==this.assignmentRequestNumber) return;
                this.routineAssignments.set(list);
                this.routineAssignmentsLoading.set(false);
            },
            error: err => {
                if(this.selectedRoutineId!==rutinaId || requestNumber!==this.assignmentRequestNumber) return;
                this.error.set(apiError(err));
                this.routineAssignmentsLoading.set(false);
            }
        });
    }
    cancelAssignment(r:Routine,a:Assignment){
        if (this.cancellingAssignmentId()!==null || a.estado!=='ACTIVA') return;
        const alumno=this.studentFor(a.clienteId);
        const nombre=alumno?`${alumno.clienteNombre} ${alumno.clienteApellido}`:`alumno #${a.clienteId}`;
        if(!window.confirm(`¿Quitar «${r.nombre}» a ${nombre}? Dejará de ver esta rutina, pero sus entrenamientos anteriores se conservarán.`)) return;
        this.cancellingAssignmentId.set(a.id);
        this.error.set('');
        this.notice.set('');
        this.api.cancelRoutineAssignment(r.id,a.id).subscribe({
            next: () => {
                this.cancellingAssignmentId.set(null);
                this.notice.set(`Se retiró «${r.nombre}» de ${nombre}. El historial se conserva.`);
                if(this.selectedRoutineId===r.id) this.loadRoutineAssignments(r.id);
            },
            error: e => { this.cancellingAssignmentId.set(null); this.error.set(apiError(e)); }
        });
    }

    tab: 'rutinas' | 'ejercicios' = 'rutinas';
    routineQuery = '';
    routineStatus: 'todas' | 'activas' | 'archivadas' = 'activas';
    routineSort: 'nombre' | 'ejercicios' | 'estado' = 'nombre';
    routinePage = 1;
    readonly pageSize = 10;
    selectedRoutineId: number | null = null;
    selectedClientRoutineId: number | null = null;
    selectClientRoutine(id:number){this.selectedClientRoutineId=id;}
    // No interceptar las teclas de los botones, enlaces ni detalles internos.
    onClientRoutineKeydown(event:Event,id:number){
        if(event.target!==event.currentTarget)return;
        const key=(event as KeyboardEvent).key;
        if(key==='Enter'||key===' '){event.preventDefault();this.selectClientRoutine(id);}
    }
    exerciseGroup = '';
    routineSeries(r: Routine) { return r.ejercicios.reduce((sum, e) => sum + e.seriesObjetivo, 0); }
    routineMinutes(r: Routine) { return Math.round(r.ejercicios.reduce((sum, e) => sum + e.descansoSeg * Math.max(0,e.seriesObjetivo-1), 0)/60); }
    get activeCount() { return this.routines().filter(r => r.activa).length; }
    get archivedCount() { return this.routines().filter(r => !r.activa).length; }
    get filteredRoutines(): Routine[] {
        const query = this.routineQuery.trim().toLocaleLowerCase();
        const matches = this.routines().filter(r => {
            if (this.routineStatus === 'activas' && !r.activa) return false;
            if (this.routineStatus === 'archivadas' && r.activa) return false;
            return !query || [r.nombre, r.descripcion, ...r.ejercicios.map(e => e.nombreEjercicio)]
                .join(' ').toLocaleLowerCase().includes(query);
        });
        return matches.sort((a, b) => this.routineSort === 'ejercicios'
            ? b.ejercicios.length - a.ejercicios.length || a.nombre.localeCompare(b.nombre, 'es')
            : this.routineSort === 'estado'
                ? Number(b.activa) - Number(a.activa) || a.nombre.localeCompare(b.nombre, 'es')
                : a.nombre.localeCompare(b.nombre, 'es'));
    }
    get pageCount() { return Math.max(1, Math.ceil(this.filteredRoutines.length / this.pageSize)); }
    get visibleRoutines() {
        return this.filteredRoutines.slice((Math.min(this.routinePage, this.pageCount) - 1) * this.pageSize,
            Math.min(this.routinePage, this.pageCount) * this.pageSize);
    }
    get selectedRoutine() { return this.routines().find(r => r.id === this.selectedRoutineId) || null; }
    get groups() { return [...new Set(this.exercises().map(e => e.grupoMuscular).filter(Boolean))].sort((a,b) => a.localeCompare(b,'es')); }
    get catalogExercises() { return this.filteredExercises.filter(e => !this.exerciseGroup || e.grupoMuscular === this.exerciseGroup); }
    chooseRoutine(id: number) {
        if(this.selectedRoutineId === id) return;
        this.selectedRoutineId = id;
        this.showPreviousAssignments=false;
        this.loadRoutineAssignments(id);
    }
    updateRoutineFilters() {
        this.routinePage=1;
        if(!this.filteredRoutines.some(r=>r.id===this.selectedRoutineId)) {
            this.selectedRoutineId=this.filteredRoutines[0]?.id??null;
            this.showPreviousAssignments=false;
            this.loadRoutineAssignments(this.selectedRoutineId);
        }
    }
    clearRoutineFilters() { this.routineQuery = ''; this.routineStatus = 'todas'; this.routineSort = 'nombre'; this.updateRoutineFilters(); }
    changeRoutinePage(delta: number) { this.routinePage = Math.max(1, Math.min(this.pageCount, this.routinePage + delta)); }
    selectTab(name: 'rutinas'|'ejercicios') { this.tab = name; this.searchExercise = ''; }

    showRoutine = false;
    editingRoutineId:number|null=null;
    showExercise = false;
    exerciseForm = { nombre: '', descripcion: '', grupoMuscular: '', equipo: '', videoUrl: '' };
    quickExerciseRow: RoutineExerciseDraft | null = null;
    quickExerciseSaving = signal(false);
    quickExerciseError = signal('');
    quickExerciseForm = { nombre: '', descripcion: '', grupoMuscular: '', equipo: '', videoUrl: '' };
    beginInlineExercise(row: RoutineExerciseDraft) {
        this.quickExerciseRow = row;
        this.quickExerciseError.set('');
        this.quickExerciseForm = { nombre: '', descripcion: '', grupoMuscular: '', equipo: '', videoUrl: '' };
    }
    closeInlineExercise() { if (!this.quickExerciseSaving()) this.quickExerciseRow = null; }
    saveInlineExercise() {
        const row = this.quickExerciseRow;
        const f = this.quickExerciseForm;
        if (!row || this.quickExerciseSaving() || !f.nombre.trim() || !f.grupoMuscular.trim()) return;
        this.quickExerciseSaving.set(true);
        this.quickExerciseError.set('');
        this.api.createExercise({...f, nombre:f.nombre.trim(), grupoMuscular:f.grupoMuscular.trim()}).subscribe({
            next: e => {
                this.exercises.update(list => [...list.filter(x => x.id !== e.id), e]);
                // Keep the routine form, ordering, series and all other fields unchanged.
                if (this.routineItems.includes(row)) row.ejercicioId = e.id;
                this.quickExerciseRow = null;
                this.quickExerciseSaving.set(false);
            },
            error: e => { this.quickExerciseSaving.set(false); this.quickExerciseError.set(apiError(e)); }
        });
    }
    routineForm = { nombre: '', descripcion: '' };
    routineItems: RoutineExerciseDraft[] = [blankItem()];
    assignClient: Record<number, number> = {};
    searchExercise = '';
    get studentOptions(): SearchOption[] {
        return this.students().map(c => ({ id: c.clienteId, label: `${c.clienteNombre} ${c.clienteApellido}`, detail: c.clienteCorreo }));
    }
    exerciseOptionsFor(row: RoutineExerciseDraft): SearchOption[] {
        // Prevent adding the same exercise twice to the routine.
        const used = new Set(this.routineItems.filter(i => i !== row && i.ejercicioId > 0).map(i => Number(i.ejercicioId)));
        return this.exercises().filter(e => !used.has(e.id))
          .map(e => ({ id: e.id, label: e.nombre, detail: e.grupoMuscular }));
    }
    private requestedRoutineId=0;
    ngOnInit() {
        this.route.queryParamMap.subscribe(params=>{
            const id=Number(params.get('rutina'));
            if(Number.isSafeInteger(id)&&id>0){
                this.requestedRoutineId=id;
                if(this.auth.role()==='CLIENTE')this.selectedClientRoutineId=id;
                if(this.auth.role()==='ENTRENADOR' && this.routines().length) this.focusRoutine(id);
            }
        });
        if (this.auth.role() === 'ENTRENADOR') {
            this.route.queryParamMap.subscribe(params => {
                const clientId = Number(params.get('cliente'));
                if (clientId > 0) this.assignClient[-1] = clientId;
                if (params.get('tab') === 'ejercicios') this.tab = 'ejercicios';
            });
        }
        this.reload();
    }
    private focusRoutine(id:number){
        const routine=this.routines().find(r=>r.id===id);
        if(!routine)return;
        this.tab='rutinas';this.routineQuery='';
        this.routineStatus=routine.activa?'activas':'archivadas';
        const ix=this.filteredRoutines.findIndex(x=>x.id===id);
        this.routinePage=Math.floor(Math.max(0,ix)/this.pageSize)+1;
        this.selectedRoutineId=id;this.loadRoutineAssignments(id);
    }
    get highlightedRoutineId(){return this.requestedRoutineId;}
    get requestedRoutineMissing(){return this.auth.role()==='CLIENTE' && this.requestedRoutineId>0 && !this.loading() && !this.assignments().some(a=>a.rutina.id===this.requestedRoutineId);}
    get filteredExercises() { const q = this.searchExercise.trim().toLocaleLowerCase(); return this.exercises().filter(x => !q || `${x.nombre} ${x.grupoMuscular}`.toLocaleLowerCase().includes(q)); }
    availableFor(row: RoutineExerciseDraft) { const used = new Set(this.routineItems.filter(i => i !== row && i.ejercicioId > 0).map(i => Number(i.ejercicioId))); return this.filteredExercises.filter(e => !used.has(e.id)); }
    get selectedCount() { return this.routineItems.filter(x => Number(x.ejercicioId) > 0).length; }
    get canCreateRoutine() {
        return !!this.routineForm.nombre.trim() && this.routineItems.length > 0 &&
            this.routineItems.every(i => Number(i.ejercicioId) > 0 && Number(i.seriesObjetivo) >= 1 && Number(i.repsObjetivo) >= 1 &&
                Number(i.descansoSeg) >= 0 && Number(i.cargaObjetivoKg) >= 0) &&
            new Set(this.routineItems.map(i => Number(i.ejercicioId))).size === this.routineItems.length;
    }
    openRoutine(r?:Routine) {
        this.editingRoutineId=r?r.id:null;
        this.routineForm=r?{nombre:r.nombre,descripcion:r.descripcion||''}:{nombre:'',descripcion:''};
        this.routineItems=r?r.ejercicios.map(e=>({ejercicioId:e.ejercicioId,seriesObjetivo:e.seriesObjetivo,
          repsObjetivo:e.repsObjetivo,descansoSeg:e.descansoSeg,cargaObjetivoKg:e.cargaObjetivoKg??0,notas:e.notas||''})):[blankItem()];
        this.quickExerciseRow=null;this.searchExercise='';this.showRoutine=true;this.error.set('');this.notice.set('');
    }
    duplicateRoutine(r:Routine){
        this.openRoutine(r);this.editingRoutineId=null;this.routineForm.nombre=`${r.nombre} (copia)`;
    }
    removeRoutine(r:Routine){
        if(this.saving() || !r.activa)return;
        if(!window.confirm(`¿Archivar «${r.nombre}»? Se conservarán sus ejercicios y su historial. Los alumnos no podrán iniciar nuevas sesiones con esta rutina mientras esté archivada.`))return;
        this.saving.set(true);this.error.set('');
        this.api.archiveRoutine(r.id).subscribe({
          next:()=>{
            this.saving.set(false);
            this.notice.set('Rutina archivada. Puedes consultarla en Archivadas.');
            this.routineStatus='archivadas';
            this.routineQuery='';
            this.routinePage=1;
            this.selectedRoutineId=r.id;
            this.reload();
          },
          error:e=>this.fail(e)
        });
    }
    reactivateRoutine(r:Routine){
        if(this.saving() || r.activa)return;
        if(!window.confirm(`¿Reactivar «${r.nombre}»? Volverá a estar disponible para asignar y también para alumnos que conserven asignaciones activas.`))return;
        this.saving.set(true);this.error.set('');
        this.api.reactivateRoutine(r.id).subscribe({
          next:()=>{
            this.saving.set(false);
            this.notice.set('Rutina reactivada correctamente.');
            this.routineStatus='activas';
            this.routineQuery='';
            this.routinePage=1;
            this.selectedRoutineId=r.id;
            this.reload();
          },
          error:e=>this.fail(e)
        });
    }
    addItem() { if (this.routineItems.length < 30)
        this.routineItems.push(blankItem()); }
    removeItem(index: number) { if (this.routineItems.length > 1) {
        if (this.quickExerciseRow === this.routineItems[index]) this.quickExerciseRow = null;
        this.routineItems.splice(index, 1); } }
    moveItem(index: number, delta: number) { const next = index + delta; if (next < 0 || next >= this.routineItems.length)
        return; const item = this.routineItems.splice(index, 1)[0]; this.routineItems.splice(next, 0, item); }
    reload() {
        this.loading.set(true);
        this.error.set('');
        if (this.auth.role() === 'ENTRENADOR') {
            forkJoin({ routines: this.api.allTrainerRoutines(), exercises: this.api.allTrainerExercises(), students: this.api.allTrainerClients() }).subscribe({
                next: r => {
                    this.routines.set(r.routines);
                    this.exercises.set(r.exercises);
                    this.students.set(r.students);
                    if (!this.selectedRoutineId || !r.routines.some(x => x.id === this.selectedRoutineId)) {
                        this.selectedRoutineId = r.routines.find(x => x.activa)?.id ?? r.routines[0]?.id ?? null;
                    }
                    if (this.assignClient[-1] && this.selectedRoutineId &&
                        r.students.some(s => s.clienteId === this.assignClient[-1])) {
                        this.assignClient[this.selectedRoutineId] = this.assignClient[-1];
                        delete this.assignClient[-1];
                    }
                    if(this.requestedRoutineId>0)this.focusRoutine(this.requestedRoutineId);
                    this.routinePage = Math.min(this.routinePage, this.pageCount);
                    this.loadRoutineAssignments(this.selectedRoutineId);
                    this.loading.set(false);
                }, error: e => this.fail(e)
            });
        }
        else if (this.auth.role() === 'CLIENTE') {
            forkJoin({ assignments: this.api.myRoutines(), sessions: this.api.workoutSessions(), access: this.api.trainingAccess() }).subscribe({
                next: r => {
                    const active=r.assignments.content.filter(a => a.estado === 'ACTIVA' && a.rutina.activa);
                    this.assignments.set(active);
                    if(!active.some(a=>a.rutina.id===this.selectedClientRoutineId)){
                        this.selectedClientRoutineId=active.find(a=>a.rutina.id===this.requestedRoutineId)?.rutina.id ?? active[0]?.rutina.id ?? null;
                    }
                    this.sessions.set(r.sessions.content);this.access.set(r.access);this.loading.set(false);
                }, error: e => this.fail(e)
            });
        }
        else
            this.loading.set(false);
    }
    createExercise() {
        if (this.saving())
            return;
        this.saving.set(true);
        this.error.set('');
        this.notice.set('');
        this.api.createExercise(this.exerciseForm).subscribe({
            next: () => {
                this.notice.set('Ejercicio guardado en el catálogo.');
                this.saving.set(false);
                this.exerciseForm = { nombre: '', descripcion: '', grupoMuscular: '', equipo: '', videoUrl: '' };
                this.showExercise = false;
                this.reload();
            }, error: e => this.fail(e)
        });
    }
    createRoutine() {
        if (this.saving() || this.quickExerciseSaving() || !this.canCreateRoutine)
            return;
        this.saving.set(true);
        this.error.set('');
        this.notice.set('');
        const ejercicios = this.routineItems.map((it, index) => ({
            ejercicioId: Number(it.ejercicioId), orden: index + 1, seriesObjetivo: Number(it.seriesObjetivo),
            repsObjetivo: Number(it.repsObjetivo), descansoSeg: Number(it.descansoSeg),
            cargaObjetivoKg: Number(it.cargaObjetivoKg), notas: it.notas
        }));
        const payload={nombre:this.routineForm.nombre.trim(),descripcion:this.routineForm.descripcion.trim(),ejercicios};
        const req=this.editingRoutineId!==null?this.api.updateRoutine(this.editingRoutineId,payload):this.api.createRoutine(payload);
        req.subscribe({
            next: () => { this.notice.set(this.editingRoutineId!==null?'Rutina actualizada':`Rutina creada con ${ejercicios.length} ejercicio(s).`); this.editingRoutineId=null; this.saving.set(false); this.routineForm = { nombre: '', descripcion: '' }; this.routineItems = [blankItem()]; this.showRoutine = false; this.reload(); },
            error: e => this.fail(e)
        });
    }
    assign(r: Routine) {
        const id = Number(this.assignClient[r.id]);
        if (!id || this.assigningId() !== null)
            return;
        this.assigningId.set(r.id);
        this.error.set('');
        this.notice.set('');
        this.api.assignRoutine(r.id, id).subscribe({
            next: () => { this.notice.set('Rutina asignada correctamente.'); this.assignClient[r.id] = 0; this.assigningId.set(null); if(this.selectedRoutineId===r.id) this.loadRoutineAssignments(r.id); },
            error: e => { this.error.set(apiError(e)); this.assigningId.set(null); }
        });
    }
    beginEditVideo(e:Exercise){this.editingVideo=e;this.videoInput=e.videoUrl||'';this.error.set('');}
    saveVideo(){if(!this.editingVideo||this.saving())return;
      this.saving.set(true);this.api.updateExerciseVideo(this.editingVideo.id,this.videoInput).subscribe({
        next:()=>{this.editingVideo=null;this.saving.set(false);this.notice.set('Referencia de video guardada.');this.reload();},
        error:e=>this.fail(e)
      });
    }
    start(a: Assignment) {
        if (this.saving() || !this.access()?.permitido)return;
        this.saving.set(true);
        this.error.set('');
        this.api.beginSession(a.id).subscribe({ next: () => { this.saving.set(false); this.router.navigateByUrl('/sistema/progreso'); }, error: e => this.fail(e) });
    }
    hasActiveSession() { return this.sessions().some(x => x.estado === 'EN_CURSO'); }
    private fail(e: unknown) { this.error.set(apiError(e)); this.loading.set(false); this.saving.set(false); }
}
