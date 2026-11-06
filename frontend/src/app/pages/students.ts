import { VideoReference } from '../shared/video-reference';
import { ModalFocus } from '../shared/modal-focus';
import { Component, OnInit, DestroyRef, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { CommonModule } from '@angular/common';
import { ActivatedRoute, RouterLink } from '@angular/router';
import { FormsModule } from '@angular/forms';
import { SearchPicker, SearchOption } from '../shared/search-picker';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import { SessionDetail, Exercise, ExerciseProgressPoint, Session, TrainerRelation, PremiumAttention, Tier, apiError } from '../core/models';
@Component({ standalone: true, imports: [CommonModule, FormsModule, SearchPicker, VideoReference, ModalFocus, RouterLink], templateUrl: './students.html' })
export class Students implements OnInit {
    auth = inject(AuthService);
    private api = inject(ApiService);
    private route = inject(ActivatedRoute);
    private destroyRef = inject(DestroyRef);
    private requestedClientId = 0;
    students = signal<TrainerRelation[]>([]);
    sessions = signal<Session[]>([]);
    sessionDetail=signal<SessionDetail|null>(null);
    sessionDetailLoading=signal(false);
    historyOpen=false;
    historyPage=0;
    history=signal<import('../core/models').Page<Session>|null>(null);
    openHistory(){if(!this.selectedId)return;this.historyOpen=true;this.historyPage=0;this.loadHistory();}
    loadHistory(){this.api.trainerClientSessions(this.selectedId,this.historyPage).subscribe({next:r=>this.history.set(r),error:e=>this.detailError.set(apiError(e))});}
    changeHistory(delta:number){this.historyPage=Math.max(0,Math.min((this.history()?.totalPages||1)-1,this.historyPage+delta));this.loadHistory();}
    openSessionDetail(id:number){if(!this.selectedId)return;this.historyOpen=false;
       this.sessionDetailLoading.set(true);
       this.api.trainerSessionDetail(Number(this.selectedId),id).subscribe({
         next:r=>{this.sessionDetail.set(r);this.sessionDetailLoading.set(false);},
         error:e=>{this.detailError.set(apiError(e));this.sessionDetailLoading.set(false);}
       });
    }
    exercises = signal<Exercise[]>([]);
    points = signal<ExerciseProgressPoint[]>([]);
    premium = signal<PremiumAttention[]>([]);
    membershipTier = signal<Tier|null>(null);
    premiumSaving=signal(false);
    premiumNote=''; premiumNotice='';
    get eligiblePremium(){return this.membershipTier()==='PREMIUM';}
    loadPremium(){if(!this.selectedId)return;
      const id=Number(this.selectedId);
      this.api.trainerTier(id).subscribe({next:r=>this.membershipTier.set(r.nivel as Tier),error:()=>this.membershipTier.set(null)});
      this.api.trainerPremium(id).subscribe({next:r=>this.premium.set(r),error:()=>this.premium.set([])});
    }
    evaluation(){if(this.premiumSaving()||!this.selectedId||this.premiumNote.trim().length<10)return;
      this.premiumSaving.set(true);this.detailError.set('');
      this.api.addEvaluation(Number(this.selectedId),this.premiumNote).subscribe({next:()=>{this.premiumSaving.set(false);this.premiumNote='';this.premiumNotice='Evaluación guardada';this.loadPremium();},error:e=>{this.premiumSaving.set(false);this.detailError.set(apiError(e));}});
    }

    loading = signal(true);
    detailLoading = signal(false);
    error = signal('');
    detailError = signal('');
    filter = '';
    selectedId = 0;
    exerciseId = 0;
    get exerciseOptions(): SearchOption[] {
        return this.exercises().map(e => ({ id: e.id, label: e.nombre, detail: e.grupoMuscular }));
    }
    ngOnInit() {
        // Aceptar enlaces directos desde Alimentación (?cliente=ID), incluso si
        // el router reutiliza esta pantalla con parámetros diferentes.
        this.route.queryParamMap.pipe(takeUntilDestroyed(this.destroyRef)).subscribe(params => {
            const raw = params.get('cliente');
            const id = raw ? Number(raw) : 0;
            this.requestedClientId = Number.isSafeInteger(id) && id > 0 ? id : 0;
            this.selectRequestedClient();
        });
        this.reload();
    }
    private selectRequestedClient() {
        if (!this.requestedClientId) return;
        const student = this.students().find(c => c.clienteId === this.requestedClientId);
        if (!student) return; // Todavía cargando, o alumno no vinculado.
        this.filter = ''; // Garantizar que el alumno seleccionado sea visible.
        if (this.selectedId !== student.clienteId) this.choose(student);
    }
    get filtered() { const q = this.filter.trim().toLocaleLowerCase(); return this.students().filter(c => !q || `${c.clienteNombre} ${c.clienteApellido} ${c.clienteCorreo}`.toLocaleLowerCase().includes(q)); }
    get selected() { return this.students().find(s => s.clienteId === Number(this.selectedId)) || null; }
    get selectedFullName() { return this.selected ? `${this.selected.clienteNombre} ${this.selected.clienteApellido}` : ''; }
    get completedCount() { return this.sessions().filter(s => s.estado === 'COMPLETADA').length; }
    barPercent(p: ExerciseProgressPoint) { return Math.max(6, Math.round(Number(p.cargaKg) / this.maxLoad * 100)); }
    get maxLoad() { return Math.max(1, ...this.points().map(p => Number(p.cargaKg) || 0)); }
    barWidth(p: ExerciseProgressPoint) { return `${Math.max(6, Math.round(100 * Number(p.cargaKg) / this.maxLoad))}%`; }
    reload() {
        if (this.auth.role() !== 'ENTRENADOR') {
            this.loading.set(false);
            return;
        }
        this.loading.set(true);
        this.error.set('');
        this.api.allTrainerClients().subscribe({
            next: p => {
                this.students.set(p);
                this.loading.set(false);
                if (this.selectedId && !p.some(c => c.clienteId === Number(this.selectedId))) {
                    this.selectedId = 0;
                    this.sessions.set([]);
                    this.points.set([]);
                }
                this.selectRequestedClient();
            }, error: e => { this.error.set(apiError(e)); this.loading.set(false); }
        });
        this.api.allTrainerExercises().subscribe({ next: p => this.exercises.set(p), error: e => this.error.set(apiError(e)) });
    }
    sync() {
        this.reload();
        if (this.selectedId) {
            this.api.trainerClientSessions(Number(this.selectedId)).subscribe({
                next: page => this.sessions.set(page.content),
                error: e => this.detailError.set(apiError(e))
            });
            this.loadPremium();
            if (this.exerciseId) this.loadProgress();
        }
    }
    choose(c: TrainerRelation) {
        this.selectedId = c.clienteId;this.historyOpen=false;this.sessionDetail.set(null);
        this.membershipTier.set(null);this.premium.set([]);this.premiumNotice='';this.loadPremium();
        this.detailError.set('');
        this.points.set([]);
        this.exerciseId = 0;
        this.detailLoading.set(true);
        this.api.trainerClientSessions(c.clienteId).subscribe({ next: p => { this.sessions.set(p.content); this.detailLoading.set(false); }, error: e => this.detailFail(e) });
    }
    loadProgress() {
        if (!this.selectedId || !this.exerciseId)
            return;
        this.detailError.set('');
        this.detailLoading.set(true);
        this.api.trainerExerciseProgress(Number(this.selectedId), Number(this.exerciseId)).subscribe({
            next: p => { this.points.set(p); this.detailLoading.set(false); }, error: e => this.detailFail(e)
        });
    }
    private detailFail(e: unknown) { this.detailError.set(apiError(e)); this.detailLoading.set(false); }
}
