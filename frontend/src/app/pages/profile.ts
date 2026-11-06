import { Component, inject, signal, OnInit } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService } from '../shared/api.service';
import { AuthService } from '../core/auth.service';
import { apiError } from '../core/models';

type SecurityAction = 'password' | 'email' | null;

@Component({
  standalone: true,
  imports: [CommonModule, FormsModule, RouterLink],
  templateUrl: './profile.html'
})
export class Profile implements OnInit {
  readonly auth = inject(AuthService);
  private readonly api = inject(ApiService);

  saving = signal(false);
  uploading = signal(false);
  securitySaving = signal(false);
  error = signal('');
  notice = signal('');

  tab: 'datos' | 'seguridad' = 'datos';
  securityAction: SecurityAction = null;
  showCurrentPassword = false;
  showNewPassword = false;
  showConfirmPassword = false;
  showEmailPassword = false;

  fields = {
    nombre: '', apellido: '', fechaNacimiento: '', telefono: '',
    tipoDocumento: '', numeroDocumento: '', provincia: '', ciudad: '', direccion: ''
  };
  password = { actual: '', nueva: '', confirmar: '' };
  email = { nuevoCorreo: '', password: '' };

  get maxDate(): string {
    const hoy = new Date();
    const limite = new Date(hoy.getFullYear() - 18, hoy.getMonth(), hoy.getDate());
    const yyyy = limite.getFullYear();
    const mm = String(limite.getMonth() + 1).padStart(2, '0');
    const dd = String(limite.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  get validPasswordLength(): boolean {
    return this.password.nueva.length >= 10 && this.password.nueva.length <= 72;
  }

  get passwordsMatch(): boolean {
    return !!this.password.confirmar && this.password.nueva === this.password.confirmar;
  }

  get emailUnchanged(): boolean {
    return this.email.nuevoCorreo.trim().toLowerCase() === (this.auth.user()?.correo || '').trim().toLowerCase();
  }

  ngOnInit(): void {
    this.copyUser();
    this.auth.refresh().subscribe({ next: () => this.copyUser(), error: () => {} });
  }

  copyUser(): void {
    const u = this.auth.user();
    if (!u) return;
    this.fields = {
      nombre: u.nombre, apellido: u.apellido, fechaNacimiento: u.fechaNacimiento || '',
      telefono: u.telefono || '', tipoDocumento: u.tipoDocumento || '',
      numeroDocumento: u.numeroDocumento || '', provincia: u.provincia || '',
      ciudad: u.ciudad || '', direccion: u.direccion || ''
    };
  }

  selectTab(next: 'datos' | 'seguridad'): void {
    if (this.securitySaving()) return;
    if (this.tab !== next) {
      this.tab = next;
      this.securityAction = null;
      this.clearSecurityFields();
      this.error.set('');
      this.notice.set('');
    }
  }

  toggleSecurityAction(action: Exclude<SecurityAction, null>): void {
    if (this.securitySaving()) return;
    this.securityAction = this.securityAction === action ? null : action;
    this.clearSecurityFields();
    this.error.set('');
    this.notice.set('');
  }

  private clearSecurityFields(): void {
    this.password = { actual: '', nueva: '', confirmar: '' };
    this.email = { nuevoCorreo: '', password: '' };
    this.showCurrentPassword = false;
    this.showNewPassword = false;
    this.showConfirmPassword = false;
    this.showEmailPassword = false;
  }

  save(): void {
    if (this.saving()) return;
    if (this.fields.fechaNacimiento && this.fields.fechaNacimiento > this.maxDate) {
      this.error.set('La fecha de nacimiento debe corresponder a una persona de al menos 18 años.');
      return;
    }
    this.saving.set(true); this.error.set(''); this.notice.set('');
    this.api.myProfile({
      ...this.fields,
      fechaNacimiento: this.fields.fechaNacimiento || null,
      tipoDocumento: this.fields.tipoDocumento || null,
      numeroDocumento: this.fields.numeroDocumento || null
    }).subscribe({
      next: u => { this.auth.replaceUser(u); this.notice.set('Tus datos personales se guardaron correctamente.'); this.saving.set(false); },
      error: e => { this.error.set(apiError(e)); this.saving.set(false); }
    });
  }

  photo(e: Event): void {
    const input = e.target as HTMLInputElement;
    const file = input.files?.[0];
    if (!file) return;
    if (file.size > 2_000_000 || !['image/jpeg', 'image/png'].includes(file.type)) {
      this.error.set('Selecciona un JPG o PNG de hasta 2 MB'); input.value = ''; return;
    }
    this.uploading.set(true); this.error.set(''); this.notice.set('');
    this.api.profilePhoto(file).subscribe({
      next: u => { this.auth.replaceUser(u); this.uploading.set(false); this.notice.set('Foto actualizada'); input.value = ''; },
      error: e => { this.error.set(apiError(e)); this.uploading.set(false); input.value = ''; }
    });
  }

  removePhoto(): void {
    if (this.uploading()) return;
    this.uploading.set(true); this.error.set(''); this.notice.set('');
    this.api.removePhoto().subscribe({
      next: u => { this.auth.replaceUser(u); this.uploading.set(false); this.notice.set('Foto eliminada'); },
      error: e => { this.error.set(apiError(e)); this.uploading.set(false); }
    });
  }

  changePassword(): void {
    if (this.securitySaving() || !this.password.actual || !this.validPasswordLength) return;
    if (!this.passwordsMatch) {
      this.error.set('Las contraseñas nuevas no coinciden.'); return;
    }
    this.securitySaving.set(true); this.error.set(''); this.notice.set('');
    this.api.changePassword(this.password.actual, this.password.nueva).subscribe({
      next: () => {
        this.clearSecurityFields();
        this.securitySaving.set(false);
        // El backend invalida las sesiones anteriores al actualizar la contraseña.
        this.auth.logout();
      },
      error: e => { this.error.set(apiError(e)); this.securitySaving.set(false); }
    });
  }

  requestEmail(): void {
    if (this.securitySaving() || !this.email.password || !this.email.nuevoCorreo.trim()) return;
    if (this.emailUnchanged) {
      this.error.set('El correo nuevo debe ser diferente del actual.'); return;
    }
    this.securitySaving.set(true); this.error.set(''); this.notice.set('');
    this.api.requestEmail(this.email.password, this.email.nuevoCorreo.trim()).subscribe({
      next: r => {
        this.securitySaving.set(false);
        this.securityAction = null;
        this.clearSecurityFields();
        this.notice.set(r.mensaje || 'Enviamos un enlace de confirmación al correo nuevo.');
      },
      error: e => { this.error.set(apiError(e)); this.securitySaving.set(false); }
    });
  }
}
