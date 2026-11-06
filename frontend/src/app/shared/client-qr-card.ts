import { CommonModule } from '@angular/common';
import { Component, DestroyRef, OnDestroy, OnInit, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { ApiService } from './api.service';
import { AccessCredential } from '../core/access.models';
import { apiError } from '../core/models';

/** Tarjeta reutilizable de acceso. Se crea solo con una membresía vigente. */
@Component({
  selector: 'gf-client-qr-card',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './client-qr-card.html'
})
export class ClientQrCard implements OnInit, OnDestroy {
  private readonly api = inject(ApiService);
  private readonly destroyRef = inject(DestroyRef);
  readonly credential = signal<AccessCredential | null>(null);
  readonly busy = signal(false);
  readonly error = signal('');
  readonly remaining = signal(0);
  private expiresAt = 0;
  private rotationTimer: ReturnType<typeof setInterval> | null = null;
  private countdownTimer: ReturnType<typeof setInterval> | null = null;

  ngOnInit(): void {
    this.refresh();
    this.rotationTimer = setInterval(() => {
      if (!document.hidden && navigator.onLine) this.refresh();
    }, 28000);
    this.countdownTimer = setInterval(() => this.tick(), 1000);
    document.addEventListener('visibilitychange', this.onVisible);
    window.addEventListener('online', this.onVisible);
  }

  ngOnDestroy(): void {
    if (this.rotationTimer) clearInterval(this.rotationTimer);
    if (this.countdownTimer) clearInterval(this.countdownTimer);
    document.removeEventListener('visibilitychange', this.onVisible);
    window.removeEventListener('online', this.onVisible);
  }

  private readonly onVisible = (): void => {
    if (!document.hidden && navigator.onLine && this.remaining() < 10) this.refresh();
  };

  refresh(): void {
    if (this.busy() || document.hidden || !navigator.onLine) return;
    this.busy.set(true);
    this.error.set('');
    this.api.issueQr().pipe(takeUntilDestroyed(this.destroyRef)).subscribe({
      next: qr => {
        this.credential.set(qr);
        this.expiresAt = new Date(qr.expiraEn).getTime();
        this.tick();
        this.busy.set(false);
      },
      error: err => {
        this.credential.set(null);
        this.remaining.set(0);
        this.error.set(apiError(err));
        this.busy.set(false);
      }
    });
  }

  private tick(): void {
    this.remaining.set(Math.max(0, Math.ceil((this.expiresAt - Date.now()) / 1000)));
  }

  get qrSrc(): string {
    const qr = this.credential();
    return qr ? `data:image/png;base64,${qr.imagenBase64}` : '';
  }
}
