import { AccessibilityTrigger } from '../shared/accessibility-trigger';
import {Component,inject,signal} from '@angular/core';
import {FormsModule} from '@angular/forms';
import {CommonModule} from '@angular/common';
import {Router,RouterLink} from '@angular/router';
import {AuthService} from '../core/auth.service';
import {apiError} from '../core/models';
@Component({standalone:true,imports: [CommonModule,FormsModule,RouterLink, AccessibilityTrigger],templateUrl:'./register.html'})
export class Register {
  private auth=inject(AuthService);
  private router=inject(Router);
  datos={nombre:'',apellido:'',correo:'',fechaNacimiento:'',password:''};
  confirmarPassword='';
  mostrarPassword=false;
  mostrarConfirmacion=false;

  // La API exige solamente entre 12 y 64 caracteres.
  // Los demás indicadores son recomendaciones, no restricciones nuevas.
  get cumpleLongitud(): boolean {
    const longitud = this.datos.password.length;
    return longitud >= 12 && longitud <= 64;
  }
  get tieneMayuscula(): boolean { return /\p{Lu}/u.test(this.datos.password); }
  get tieneMinuscula(): boolean { return /\p{Ll}/u.test(this.datos.password); }
  get tieneNumero(): boolean { return /\p{N}/u.test(this.datos.password); }
  get tieneSimbolo(): boolean { return /[^\p{L}\p{N}\s]/u.test(this.datos.password); }
  get coinciden(): boolean {
    return this.confirmarPassword.length > 0 && this.datos.password === this.confirmarPassword;
  }
  loading=signal(false);
  error=signal('');
  get maxDate(): string {
    const hoy = new Date();
    const limite = new Date(hoy.getFullYear() - 18, hoy.getMonth(), hoy.getDate());
    const yyyy = limite.getFullYear();
    const mm = String(limite.getMonth() + 1).padStart(2, '0');
    const dd = String(limite.getDate()).padStart(2, '0');
    return `${yyyy}-${mm}-${dd}`;
  }

  submit(){
    if (this.loading()) return;
    if (!this.cumpleLongitud) {
      this.error.set('La contraseña debe tener entre 12 y 64 caracteres.');
      return;
    }
    if (!this.coinciden) {
      this.error.set('Confirma la contraseña: ambos campos deben coincidir.');
      return;
    }
    if (!this.datos.fechaNacimiento || this.datos.fechaNacimiento > this.maxDate) {
      this.error.set('Debes tener al menos 18 años para crear una cuenta.');
      return;
    }
    this.loading.set(true);this.error.set('');
    this.auth.register(this.datos).subscribe({
      next:(r)=>this.router.navigate(['/verifica-tu-correo'],{queryParams:{correo:r.correo,envio:r.correoEnviado?'ok':'pendiente'}}),
      error:e=>{this.loading.set(false);this.error.set(apiError(e));}
    });
  }
}
