import { Component, OnInit, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { catchError, forkJoin, of, switchMap } from 'rxjs';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import { ClientQrCard } from '../shared/client-qr-card';
import {
  Page, User, Membership, MyMembership, AttendanceSummary, Attendance,
  Assignment, CashSummary, Payment, FoodPlan, FoodMeal, PremiumAttention, GymAccess, apiError
} from '../core/models';
import { AccessTerminal } from '../core/access.models';

type MembersByLevel = Record<'BASIC' | 'PLUS' | 'PREMIUM' | 'LEGACY', number>;
type WorkoutSummary = { sesionesCompletadas: number; sesionesEnCurso: number };
const EMPTY_ASSIGNMENTS: Page<Assignment> = { content: [], totalElements: 0, totalPages: 0, number: 0, size: 0 };

@Component({ standalone: true, imports: [CommonModule, RouterLink, ClientQrCard], templateUrl: './dashboard.html' })
export class Dashboard implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);
  readonly loading = signal(true);
  readonly ready = signal(false);
  readonly error = signal('');
  readonly data = signal<Record<string, unknown>>({});
  private inFlight = false;

  ngOnInit(): void { this.reload(); }

  reload(): void {
    if (this.inFlight) return;
    this.inFlight = true;
    if (!this.ready()) this.loading.set(true);
    this.error.set('');
    const role = this.auth.role();
    if (role === 'ADMIN') {
      forkJoin({
        users: this.api.users(), members: this.api.membershipSummary(),
        attendance: this.api.adminAttendanceSummary(), recentAccess: this.api.adminAttendance(),
        cash: this.api.adminCashSummary(), payments: this.api.adminPayments(0), terminals: this.api.terminals()
      }).subscribe({ next: result => this.accept(result), error: e => this.fail(e) });
    } else if (role === 'ENTRENADOR') {
      forkJoin({
        clients: this.api.trainerClients(), routines: this.api.trainerRoutines(), exercises: this.api.exercises()
      }).subscribe({ next: result => this.accept(result), error: e => this.fail(e) });
    } else {
      // Importante: Basic y cuentas sin membresía no deben consultar endpoints reservados a Plus/Premium.
      this.api.membership().pipe(switchMap(result => {
        const m = result.membresia;
        const active = !!m && m.estado === 'ACTIVA' && Date.parse(m.venceEn) > Date.now() && Date.parse(m.inicioEn) <= Date.now();
        const level = active ? m!.nivelContratado : null;
        const guided = level === 'PLUS' || level === 'PREMIUM' || level === 'LEGACY';
        const premium = level === 'PREMIUM';
        return forkJoin({
          membership: of(result),
          attendance: this.api.myAttendanceSummary().pipe(catchError(() => of(null))),
          summary: guided ? this.api.workoutSummary().pipe(catchError(() => of(null))) : of(null),
          routines: guided ? this.api.myRoutines().pipe(catchError(() => of(EMPTY_ASSIGNMENTS))) : of(EMPTY_ASSIGNMENTS),
          access: guided ? this.api.trainingAccess().pipe(catchError(() => of(null))) : of(null),
          foodPlans: premium ? this.api.myFoodPlans().pipe(catchError(() => of([] as FoodPlan[]))) : of([] as FoodPlan[]),
          evaluations: premium ? this.api.myPremium().pipe(catchError(() => of([] as PremiumAttention[]))) : of([] as PremiumAttention[])
        });
      })).subscribe({ next: result => this.accept(result), error: e => this.fail(e) });
    }
  }

  private accept(value: Record<string, unknown>): void {
    this.data.set(value);
    if (this.auth.role() === 'CLIENTE') {
      this.auth.membershipLevel.set(this.memberIsActive ? this.membership?.nivelContratado || null : null);
    }
    this.ready.set(true);
    this.loading.set(false);
    this.inFlight = false;
  }
  private fail(e: unknown): void {
    this.error.set(apiError(e));
    this.loading.set(false);
    this.inFlight = false;
  }

  get users(): User[] { return this.data()['users'] as User[] || []; }
  get clientCount(): number { return this.users.filter(u => u.rol === 'CLIENTE' && u.estado === 'ACTIVO').length; }
  get missingBilling(): number {
    return this.users.filter(u => u.rol === 'CLIENTE' && u.estado === 'ACTIVO' &&
      (!u.numeroDocumento || !u.ciudad || !u.direccion)).length;
  }
  get members(): MembersByLevel {
    return this.data()['members'] as MembersByLevel || { BASIC: 0, PLUS: 0, PREMIUM: 0, LEGACY: 0 };
  }
  get totalMembers(): number {
    return (this.members.BASIC || 0) + (this.members.PLUS || 0) +
      (this.members.PREMIUM || 0) + (this.members.LEGACY || 0);
  }
  memberPercent(value: number): number {
    return this.totalMembers ? Math.max(0, Math.min(100, value / this.totalMembers * 100)) : 0;
  }
  get dayAttendance(): { ingresosRegistrados: number } | undefined {
    return this.data()['attendance'] as { ingresosRegistrados: number } | undefined;
  }
  get accessRows(): Attendance[] {
    const page = this.data()['recentAccess'] as Page<Attendance> | undefined;
    return [...(page?.content || [])].sort((a, b) =>
      new Date(b.fechaHora).getTime() - new Date(a.fechaHora).getTime()).slice(0, 5);
  }
  clientName(id: number): string {
    const user = this.users.find(u => u.id === id);
    return user ? `${user.nombre} ${user.apellido}` : `Cliente #${id}`;
  }
  get cash(): CashSummary | undefined { return this.data()['cash'] as CashSummary | undefined; }
  get payments(): Payment[] { return (this.data()['payments'] as Page<Payment> | undefined)?.content || []; }
  get terminals(): AccessTerminal[] { return this.data()['terminals'] as AccessTerminal[] || []; }
  get activeTerminals(): number { return this.terminals.filter(t => t.activa).length; }

  get membership(): Membership | null {
    return (this.data()['membership'] as MyMembership | undefined)?.membresia || null;
  }
  get memberIsActive(): boolean {
    const m = this.membership;
    if (!m || m.estado !== 'ACTIVA') return false;
    const now = Date.now();
    return Date.parse(m.inicioEn) <= now && Date.parse(m.venceEn) > now;
  }
  get daysRemaining(): number {
    if (!this.memberIsActive || !this.membership) return 0;
    return Math.max(0, Math.ceil((Date.parse(this.membership.venceEn) - Date.now()) / 86400000));
  }
  get tier(): string { return this.memberIsActive ? this.membership?.nivelContratado || '' : ''; }
  get tierLabel(): string {
    return ({ BASIC: 'Basic', PLUS: 'Plus', PREMIUM: 'Premium', LEGACY: 'Anterior' } as Record<string, string>)[this.tier] || 'Sin membresía';
  }
  get hasTrainer(): boolean { return ['PLUS', 'PREMIUM', 'LEGACY'].includes(this.tier); }
  get isPremium(): boolean { return this.tier === 'PREMIUM'; }
  get firstName(): string { return this.auth.user()?.nombre || 'Hola'; }
  get myAttendance(): AttendanceSummary | null { return this.data()['attendance'] as AttendanceSummary | null || null; }
  get routines(): Assignment[] {
    return (this.data()['routines'] as Page<Assignment> | undefined)?.content || [];
  }
  get activeRoutines(): Assignment[] {
    return this.routines.filter(r => r.estado === 'ACTIVA' && r.rutina?.activa).slice(0, 3);
  }
  get nextRoutine(): Assignment | null { return this.activeRoutines[0] || null; }
  get workoutSummary(): WorkoutSummary | null { return this.data()['summary'] as WorkoutSummary | null || null; }
  get workoutAccess(): GymAccess | null { return this.data()['access'] as GymAccess | null || null; }
  get foodPlan(): FoodPlan | null {
    return ((this.data()['foodPlans'] as FoodPlan[] | undefined) || []).find(p => p.activo) || null;
  }
  get todayMeals(): FoodMeal[] {
    const day = new Intl.DateTimeFormat('en-US', {weekday: 'short', timeZone: 'America/Guayaquil'}).format(new Date());
    const index: Record<string, number> = { Mon:1, Tue:2, Wed:3, Thu:4, Fri:5, Sat:6, Sun:7 };
    return (this.foodPlan?.comidas || []).filter(meal => meal.dia === (index[day] || 1)).slice(0, 3);
  }
  get evaluationsCount(): number {
    return ((this.data()['evaluations'] as PremiumAttention[] | undefined) || []).filter(p => p.tipo === 'EVALUACION').length;
  }
  get trainersClients(): number { return (this.data()['clients'] as Page<object> | undefined)?.totalElements || 0; }
  get trainersRoutines(): number { return (this.data()['routines'] as Page<object> | undefined)?.totalElements || 0; }
  get trainersExercises(): number { return (this.data()['exercises'] as Page<object> | undefined)?.totalElements || 0; }
}
