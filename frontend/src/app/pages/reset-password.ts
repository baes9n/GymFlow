import { AccessibilityTrigger } from '../shared/accessibility-trigger';
import { CommonModule } from '@angular/common';
import { Component, inject, OnInit, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ActivatedRoute, Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { apiError } from '../core/models';

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink, AccessibilityTrigger],
  templateUrl: './reset-password.html'
})
export class ResetPassword implements OnInit {
  private readonly auth = inject(AuthService);
  private readonly route = inject(ActivatedRoute);
  private readonly router = inject(Router);
  token = '';
  nueva = '';
  confirmar = '';
  mostrar = false;
  loading = signal(false);
  done = signal(false);
  error = signal('');

  ngOnInit(): void {
    this.token = this.route.snapshot.queryParamMap.get('token') ?? '';
    // No dejamos el token en la URL después de cargar el formulario.
    if (this.token) {
      void this.router.navigate([], {
        relativeTo: this.route,
        queryParams: { token: null },
        queryParamsHandling: 'merge',
        replaceUrl: true
      });
    } else {
      this.error.set('El enlace está incompleto. Solicita otro correo de recuperación.');
    }
  }

  submit(): void {
    if (this.loading() || !this.token || this.done()) return;
    if (this.nueva.length < 12 || this.nueva.length > 64) {
      this.error.set('La contraseña debe tener entre 12 y 64 caracteres.');
      return;
    }
    if (this.nueva !== this.confirmar) {
      this.error.set('Las contraseñas no coinciden.');
      return;
    }
    this.loading.set(true);
    this.error.set('');
    this.auth.restablecerPassword(this.token, this.nueva).subscribe({
      next: () => {
        this.loading.set(false);
        this.done.set(true);
        this.token = '';
        this.nueva = '';
        this.confirmar = '';
        this.auth.logout(false);
      },
      error: e => { this.loading.set(false); this.error.set(apiError(e)); }
    });
  }
}
