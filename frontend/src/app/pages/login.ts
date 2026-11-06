import { AccessibilityTrigger } from '../shared/accessibility-trigger';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { CommonModule } from '@angular/common';
import { Router, RouterLink } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { apiError } from '../core/models';
@Component({ standalone: true, imports: [CommonModule, FormsModule, RouterLink, AccessibilityTrigger], templateUrl: './login.html' })
export class Login {
    private auth = inject(AuthService);
    private router = inject(Router);
    correo = '';
    password = '';
    show = false;
    loading = signal(false);
    error = signal('');
    verifyPending = signal(false);
    submit() { if (this.loading())
        return; this.loading.set(true); this.error.set('');this.verifyPending.set(false); this.auth.login(this.correo.trim(), this.password).subscribe({ next: () => this.router.navigateByUrl('/sistema/panel'), error: e => { this.loading.set(false); this.error.set(apiError(e));this.verifyPending.set(e.status===403 && apiError(e).toLowerCase().includes('verific')); } }); }
}
