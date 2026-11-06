import { CommonModule } from '@angular/common';
import { Component, DestroyRef, inject, OnInit, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { HttpErrorResponse } from '@angular/common/http';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Subscription, TimeoutError, finalize, timeout } from 'rxjs';
import { GymNotification, NotificationPreferences, NotificationsService } from '../core/notifications.service';

@Component({ standalone: true, imports: [CommonModule, FormsModule, RouterLink], templateUrl: './notifications.html' })
export class Notifications implements OnInit {
  readonly svc = inject(NotificationsService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);
  private activeListRequest?: Subscription;
  private requestNumber = 0;
  private lastSyncAt = 0;

  readonly kinds = [
    { v: '', label: 'Todas' },
    { v: 'RUTINAS', label: 'Rutinas' },
    { v: 'ALIMENTACION', label: 'Alimentación' },
    { v: 'PAGOS', label: 'Pagos' },
    { v: 'MEMBRESIAS', label: 'Membresías' },
    { v: 'ENTRENADORES', label: 'Entrenadores' },
    { v: 'CITAS', label: 'Sesiones y evaluaciones' },
  ];
  readonly items = signal<GymNotification[]>([]);
  readonly loading = signal(false);
  readonly refreshing = signal(false);
  readonly loaded = signal(false);
  readonly error = signal('');
  readonly preferencesError = signal('');
  readonly saving = signal(false);
  readonly settings = signal<NotificationPreferences>({
    correoActivo: true, rutinas: true, alimentacion: true,
    pagos: true, membresias: true, entrenadores: true, citas: true,
  });
  filter = '';
  onlyUnread = false;
  page = 0;
  pages = 0;
  total = 0;
  tab: 'inbox' | 'preferences' = 'inbox';
  message = '';

  ngOnInit(): void {
    this.load();
    this.loadPreferences();
  }

  /** A single in-flight list request. A slow/failing API never leaves an endless spinner. */
  load(silent = false): void {
    if (silent && (this.loading() || this.refreshing() || !this.loaded())) return;
    const request = ++this.requestNumber;
    this.activeListRequest?.unsubscribe();
    const firstLoad = !this.loaded();
    this.loading.set(firstLoad);
    this.refreshing.set(!firstLoad);
    this.error.set('');

    this.activeListRequest = this.svc.list(this.page, this.filter, this.onlyUnread).pipe(
      timeout({ first: 10000 }),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => {
        if (request === this.requestNumber) {
          this.loading.set(false);
          this.refreshing.set(false);
        }
      }),
    ).subscribe({
      next: result => {
        if (request !== this.requestNumber) return;
        this.items.set(Array.isArray(result?.content) ? result.content : []);
        this.pages = result?.totalPages ?? 0;
        this.total = result?.totalElements ?? 0;
        this.loaded.set(true);
        this.error.set('');
        this.svc.refresh();
      },
      error: (err: unknown) => {
        if (request !== this.requestNumber) return;
        this.error.set(this.describeError(err));
      },
    });
  }

  private describeError(err: unknown): string {
    if (err instanceof TimeoutError) {
      return 'La API de notificaciones no respondió en 10 segundos. Revisa que el backend esté funcionando.';
    }
    if (err instanceof HttpErrorResponse) {
      if (err.status === 0) return 'No se pudo conectar con la API (error de red). Comprueba Spring Boot y el proxy de Angular.';
      if (err.status === 401) return 'Tu sesión ya no es válida. Vuelve a iniciar sesión.';
      if (err.status === 403) return 'La cuenta no tiene permiso para consultar las notificaciones (HTTP 403).';
      if (err.status === 404) return 'La API /api/notificaciones no está disponible (HTTP 404). Comprueba que el backend está actualizado.';
      if (err.status >= 500) return `El backend falló al consultar las notificaciones (HTTP ${err.status}). Revisa la terminal de Spring Boot.`;
      return `No se pudieron consultar las notificaciones (HTTP ${err.status}).`;
    }
    return 'No se pudieron cargar las notificaciones. Comprueba el navegador y la conexión.';
  }

  /** The Shell calls sync() periodically: only after the first successful request. */
  sync(): void {
    if (this.tab !== 'inbox' || !this.loaded() || this.loading() || this.refreshing() || this.error()) return;
    if (Date.now() - this.lastSyncAt < 45000) return;
    this.lastSyncAt = Date.now();
    this.load(true);
  }
  retry(): void { this.lastSyncAt = 0; this.load(); }
  applyFilter(): void { this.page = 0; this.load(); }
  viewPref(): void { this.tab = 'preferences'; this.message = ''; }
  viewInbox(): void { this.tab = 'inbox'; if (!this.loading() && !this.refreshing()) this.load(this.loaded()); }

  loadPreferences(): void {
    this.preferencesError.set('');
    this.svc.preferences().pipe(
      timeout({ first: 10000 }), takeUntilDestroyed(this.destroyRef),
    ).subscribe({
      next: result => this.settings.set(result),
      error: () => this.preferencesError.set('No se pudieron cargar las preferencias de correo.'),
    });
  }

  onNotificationKeydown(event: Event, n: GymNotification): void {
    if (event.target !== event.currentTarget) return;
    const key = (event as KeyboardEvent).key;
    if (key === 'Enter' || key === ' ') { event.preventDefault(); this.open(n); }
  }
  open(n: GymNotification): void {
    if (!/^\/sistema\/[a-z0-9-]+(?:\?[a-z0-9=&_-]+)?$/i.test(n.ruta)) {
      this.error.set('Esta notificación tiene un enlace que no se puede abrir.');
      return;
    }
    this.svc.markRead(n.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => this.svc.refresh(), error: () => this.svc.refresh(),
    });
    void this.router.navigateByUrl(n.ruta);
  }
  read(n: GymNotification): void {
    this.svc.markRead(n.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.items.update(items => items.map(item => item.id === n.id ? { ...item, leidaEn: new Date().toISOString() } : item));
        this.svc.refresh();
        if (this.onlyUnread) this.load(true);
      },
      error: (err: unknown) => this.error.set(this.describeError(err)),
    });
  }
  readAll(): void {
    this.svc.markAll().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.message = 'Notificaciones marcadas como leídas.';
        this.items.update(items => items.map(item => ({ ...item, leidaEn: item.leidaEn ?? new Date().toISOString() })));
        this.svc.refresh();
        this.load(true);
      },
      error: (err: unknown) => this.error.set(this.describeError(err)),
    });
  }
  remove(n: GymNotification): void {
    this.svc.remove(n.id).pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: () => {
        this.items.update(items => items.filter(item => item.id !== n.id));
        this.svc.refresh();
        this.load(true);
      },
      error: (err: unknown) => this.error.set(this.describeError(err)),
    });
  }
  save(): void {
    if (this.saving()) return;
    this.saving.set(true);
    this.message = '';
    this.preferencesError.set('');
    this.svc.savePreferences(this.settings()).pipe(
      timeout({ first: 10000 }),
      takeUntilDestroyed(this.destroyRef),
      finalize(() => this.saving.set(false)),
    ).subscribe({
      next: result => { this.settings.set(result); this.message = 'Preferencias guardadas.'; },
      error: () => this.preferencesError.set('No se pudieron guardar las preferencias.'),
    });
  }
  updateSetting<K extends keyof NotificationPreferences>(field: K, value: NotificationPreferences[K]): void {
    this.settings.update(previous => ({ ...previous, [field]: value }));
  }
  label(tipo: string): string { return this.kinds.find(kind => kind.v === tipo)?.label || 'Aviso'; }
}
