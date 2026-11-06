import { Component, EventEmitter, HostListener, Input, Output, inject, signal } from '@angular/core';
import { CommonModule } from '@angular/common';
import { FormsModule } from '@angular/forms';
import { ApiService } from './api.service';
import { User, apiError } from '../core/models';
import { ModalFocus } from './modal-focus';

/** Alta de usuarios reutilizable, sin navegar y sin perder el formulario de origen. Solo ADMIN. */
@Component({
  selector: 'gf-quick-user-create',
  standalone: true,
  imports: [CommonModule, FormsModule, ModalFocus],
  template: `
    <div class="modal-backdrop gf-quick-backdrop" (click)="close()">
      <section gfModalFocus tabindex="-1" class="modal" role="dialog" aria-modal="true"
        aria-labelledby="gf-quick-user-title" (click)="$event.stopPropagation()">
        <div class="modal-top">
          <div><span class="eyebrow">SIN SALIR DE ESTA PANTALLA</span>
            <h2 id="gf-quick-user-title">Nuevo {{role === 'CLIENTE' ? 'cliente' : 'entrenador'}}</h2>
            <p class="helper-text">Al guardar, quedará seleccionado en el formulario anterior.</p>
          </div>
          <button type="button" class="modal-close" [disabled]="saving()" (click)="close()" aria-label="Cerrar">×</button>
        </div>
        <div *ngIf="error()" class="alert error" role="alert">{{error()}}</div>
        <form #quickUserForm="ngForm" (ngSubmit)="save()">
          <div class="form-grid">
            <div><label for="quick-u-first">Nombre</label><input id="quick-u-first" name="nombre" [(ngModel)]="form.nombre" required maxlength="120" autocomplete="given-name"></div>
            <div><label for="quick-u-last">Apellido</label><input id="quick-u-last" name="apellido" [(ngModel)]="form.apellido" required maxlength="120" autocomplete="family-name"></div>
            <div class="form-span"><label for="quick-u-email">Correo electrónico</label><input id="quick-u-email" name="correo" type="email" [(ngModel)]="form.correo" email required maxlength="254" autocomplete="off"></div>
            <div><label for="quick-u-password">Contraseña temporal</label><input id="quick-u-password" name="password" type="password" [(ngModel)]="form.password" required minlength="12" maxlength="64" autocomplete="new-password"></div>
            <div><label for="quick-u-repeat">Confirmar contraseña</label><input id="quick-u-repeat" name="confirmar" type="password" [(ngModel)]="confirmation" required autocomplete="new-password" [attr.aria-invalid]="confirmation && confirmation !== form.password ? 'true' : null"></div>
            <div *ngIf="role==='CLIENTE'"><label for="quick-u-dob">Fecha de nacimiento</label><input id="quick-u-dob" name="fechaNacimiento" type="date" [(ngModel)]="form.fechaNacimiento" [max]="maxBirthDate" required><small class="form-hint">Solo mayores de 18 años.</small></div>
            <div><label for="quick-u-phone">Teléfono (opcional)</label><input id="quick-u-phone" name="telefono" [(ngModel)]="form.telefono" maxlength="30" autocomplete="off"></div>
          </div>
          <p class="helper-text" role="status" *ngIf="confirmation">{{confirmation===form.password ? 'Las contraseñas coinciden.' : 'Las contraseñas todavía no coinciden.'}}</p>
          <p class="helper-text">La contraseña debe tener entre 12 y 64 caracteres. El administrador crea la cuenta directamente, sin modificar permisos existentes.</p>
          <div class="modal-footer"><button type="button" class="btn btn-outline" [disabled]="saving()" (click)="close()">Volver sin crear</button>
          <button type="submit" class="btn btn-primary" [disabled]="saving()||quickUserForm.invalid||confirmation!==form.password||!validBirthDate">{{saving()?'Creando…':'Crear y seleccionar'}}</button></div>
        </form>
      </section>
    </div>
  `
})
export class QuickUserCreate {
  @Input({required:true}) role: 'CLIENTE' | 'ENTRENADOR' = 'CLIENTE';
  @Output() created = new EventEmitter<User>();
  @Output() closed = new EventEmitter<void>();
  private readonly api = inject(ApiService);
  readonly saving = signal(false);
  readonly error = signal('');
  confirmation = '';
  form = {nombre:'',apellido:'',correo:'',password:'',fechaNacimiento:'',telefono:''};
  get maxBirthDate(): string {
    const now = new Date();
    const d = new Date(now.getFullYear()-18,now.getMonth(),now.getDate());
    return `${d.getFullYear()}-${String(d.getMonth()+1).padStart(2,'0')}-${String(d.getDate()).padStart(2,'0')}`;
  }
  get validBirthDate(): boolean { return this.role !== 'CLIENTE' || (!!this.form.fechaNacimiento && this.form.fechaNacimiento<=this.maxBirthDate); }
  @HostListener('document:keydown.escape', ['$event'])
  escape(event: Event) { if (!this.saving()) {event.stopImmediatePropagation(); this.close();} }
  close() { if(!this.saving()) this.closed.emit(); }
  save() {
    if(this.saving()||!this.form.nombre.trim()||!this.form.apellido.trim()||!this.form.correo.trim()||
      this.form.password.length<12||this.form.password.length>64||this.form.password!==this.confirmation||!this.validBirthDate)return;
    this.saving.set(true);this.error.set('');
    this.api.createUser({...this.form,rol:this.role,fechaNacimiento:this.form.fechaNacimiento||undefined}).subscribe({
      next:user=>{this.saving.set(false);this.created.emit(user);},
      error:e=>{this.saving.set(false);this.error.set(apiError(e));}
    });
  }
}
