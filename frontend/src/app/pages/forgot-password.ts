import { AccessibilityTrigger } from '../shared/accessibility-trigger';
import { CommonModule } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { apiError } from '../core/models';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, AccessibilityTrigger],
  templateUrl: './forgot-password.html'
})
export class ForgotPassword {
  private readonly auth = inject(AuthService);
  correo = '';
  loading = signal(false);
  sent = signal(false);
  error = signal('');

  submit(): void {
    if (this.loading() || !this.correo.trim()) return;
    this.loading.set(true);
    this.error.set('');
    this.auth.solicitarRecuperacion(this.correo.trim()).subscribe({
      next: () => { this.loading.set(false); this.sent.set(true); },
      error: e => { this.loading.set(false); this.error.set(apiError(e)); }
    });
  }
}
