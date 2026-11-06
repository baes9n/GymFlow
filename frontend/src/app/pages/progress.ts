import { VideoReference } from '../shared/video-reference';
import { ModalFocus } from '../shared/modal-focus';
import { Component, OnInit, inject, signal, HostListener } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import { SessionDetail, BodyMeasure, Session, Assignment, RoutineExercise, apiError } from '../core/models';

@Component({ standalone: true, imports: [CommonModule, FormsModule, RouterLink, ModalFocus, VideoReference], templateUrl: './progress.html' })
export class Progress implements OnInit {
  @HostListener('document:keydown.escape')
  dismissDialog() { if (!this.saving()) {this.showMeasure = false;this.sessionDetail.set(null);this.historyOpen=false;} }
  auth = inject(AuthService);
  private api = inject(ApiService);
    sessions = signal<Session[]>([]);
    sessionDetail=signal<SessionDetail|null>(null);
    detailBusy=signal(false);
    historyOpen=false;
    historyPage=0;
    history=signal<import('../core/models').Page<Session>|null>(null);
    openHistory(){this.historyOpen=true;this.historyPage=0;this.loadHistory();}
    loadHistory(){this.api.workoutSessions(this.historyPage).subscribe({next:p=>this.history.set(p),error:e=>this.error.set(apiError(e))});}
    changeHistory(delta:number){this.historyPage=Math.max(0,Math.min((this.history()?.totalPages||1)-1,this.historyPage+delta));this.loadHistory();}
    notes:Record<number,string>={};
  measures = signal<BodyMeasure[]>([]);
    assignments = signal<Assignment[]>([]);
    // Se conserva el plan de la sesión EN_CURSO aunque su rutina se archive
    // durante el entrenamiento. No se vuelve a mostrar entre los planes disponibles.
    inProgressPlan = signal<RoutineExercise[]>([]);
  loading = signal(true);
  saving = signal(false);
  error = signal('');
  notice = signal('');
  showMeasure = false;
  // Solo se marcan excepciones. Normalmente se termina con un toque.
  omitted = new Set<number>();
  form = { pesoKg: null as number | null, alturaCm: null as number | null, cinturaCm: null as number | null, observacion: '' };

  ngOnInit() { this.reload(); }
  reload() {
    if (this.auth.role() !== 'CLIENTE') { this.loading.set(false); return; }
    if(this.loading()) this.loading.set(true);
    this.api.workoutSessions().subscribe({
      next: p => {
        this.sessions.set(p.content);
        const ongoing = p.content.find(session => session.estado === 'EN_CURSO');
        this.inProgressPlan.set([]);
        if (ongoing && ongoing.series.length === 0) {
          this.api.mySessionDetail(ongoing.id).subscribe({
            next: detail => {
              // No pintar resultados atrasados después de cerrar otra sesión.
              if (this.active?.id !== ongoing.id) return;
              this.inProgressPlan.set(detail.ejercicios.map(ex => ({
                id: ex.rutinaEjercicioId,
                ejercicioId: ex.ejercicioId,
                nombreEjercicio: ex.ejercicio,
                videoUrl: ex.videoUrl,
                orden: ex.orden,
                seriesObjetivo: ex.seriesObjetivo,
                repsObjetivo: ex.repsObjetivo,
                descansoSeg: ex.descansoSeg,
                cargaObjetivoKg: ex.cargaObjetivoKg,
                notas: ex.indicaciones
              })));
            },
            error: e => this.error.set(apiError(e))
          });
        }
        this.loading.set(false);
      },
      error: e => this.fail(e)
    });
    this.api.bodyMeasures().subscribe({
      next: p => this.measures.set(p.content), error: e => this.error.set(apiError(e))
    });
    this.api.myRoutines().subscribe({
      next: p => this.assignments.set(p.content), error: e => this.error.set(apiError(e))
    });
  }
  get completedCount() { return this.sessions().filter(s => s.estado === 'COMPLETADA').length; }
  get active() { return this.sessions().find(s => s.estado === 'EN_CURSO') || null; }
  get activeExercises(): RoutineExercise[] {
    const s = this.active;
    const assigned = this.assignments().find(a => a.id === s?.asignacionRutinaId);
    // Priorizar la sesión concreta: también funciona si el entrenador archivó la rutina.
    return [...(this.inProgressPlan().length ? this.inProgressPlan() : (assigned?.rutina.ejercicios || []))]
      .sort((a, b) => a.orden - b.orden);
  }
  get notesValid(){return [...this.omitted].every(id=>(this.notes[id]||'').trim().length>=5);}
  openSessionDetail(id:number){this.historyOpen=false;this.error.set('');this.detailBusy.set(true);
    this.api.mySessionDetail(id).subscribe({next:r=>{this.sessionDetail.set(r);this.detailBusy.set(false);},
      error:e=>{this.error.set(apiError(e));this.detailBusy.set(false);}});
  }
  get completedExerciseCount() { return this.activeExercises.filter(e => !this.omitted.has(e.id)).length; }
  get totalSeriesPlanned() { return this.activeExercises.filter(e => !this.omitted.has(e.id))
    .reduce((n, e) => n + e.seriesObjetivo, 0); }
  isOmitted(id: number) { return this.omitted.has(id); }
  toggleOmitted(id: number) {
    if (this.saving()) return;
    if (this.omitted.has(id)) this.omitted.delete(id);
    else this.omitted.add(id);
  }
  get measureBars() {
    const x = this.measures().filter(m => m.pesoKg != null)
      .sort((a, b) => a.registradaEn.localeCompare(b.registradaEn)).slice(-7);
    const values = x.map(a => Number(a.pesoKg));
    const min = Math.min(...values), max = Math.max(...values);
    return x.map(m => ({ weight: Number(m.pesoKg),
      label: new Date(m.registradaEn).toLocaleDateString('es-EC', { day: '2-digit', month: 'short' }),
      height: Math.max(18, Math.round(30 + 70 * (Number(m.pesoKg) - min) / (max - min || 1))) }));
  }
  measure() {
    this.saving.set(true); this.error.set('');
    this.api.createMeasure(this.form).subscribe({
      next: () => {
        this.notice.set('Medida guardada.'); this.showMeasure = false; this.saving.set(false);
        this.form = { pesoKg: null, alturaCm: null, cinturaCm: null, observacion: '' };
        this.reload();
      }, error: e => this.fail(e)
    });
  }
  finishPlanned() {
    const s = this.active;
    if (!s || this.saving() || !this.notesValid || this.completedExerciseCount === 0 || this.activeExercises.length === 0) return;
    this.saving.set(true); this.error.set(''); this.notice.set('');
    const reasons=[...this.omitted].map(id=>({rutinaEjercicioId:id,nota:(this.notes[id]||'').trim()}));
    this.api.finishPlannedSession(s.id, [...this.omitted],reasons).subscribe({
      next: () => {
        this.notice.set('Entrenamiento registrado. ¡Bien hecho!');
        this.omitted.clear(); this.notes={};this.saving.set(false); this.reload();
      }, error: e => this.fail(e)
    });
  }
  // Compatibilidad con sesiones iniciadas antes de esta actualización que ya tienen series manuales.
  finishLegacy() {
    const s = this.active;
    if (!s || this.saving()) return;
    this.saving.set(true); this.error.set('');
    this.api.finishSession(s.id).subscribe({
      next: () => { this.notice.set('Entrenamiento completado.'); this.saving.set(false); this.reload(); },
      error: e => this.fail(e)
    });
  }
  cancel() {
    const s = this.active;
    if (!s || this.saving()) return;
    this.saving.set(true); this.error.set('');
    this.api.cancelSession(s.id).subscribe({
      next: () => { this.omitted.clear(); this.notice.set('Entrenamiento cancelado.'); this.saving.set(false); this.reload(); },
      error: e => this.fail(e)
    });
  }
  private fail(e: unknown) { this.error.set(apiError(e)); this.loading.set(false); this.saving.set(false); }
}
