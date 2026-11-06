import {Component,inject,signal,OnInit} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {ApiService} from '../shared/api.service';
import {BusinessProfile,apiError} from '../core/models';
@Component({standalone:true,imports:[CommonModule,FormsModule],templateUrl:'./business.html'})
export class Business implements OnInit {
 private api=inject(ApiService);saving=signal(false);loading=signal(true);error=signal('');notice=signal('');
 profile:BusinessProfile={nombreComercial:'',razonSocial:'',ruc:'',direccion:'',provincia:'',ciudad:'',telefono:'',correo:''};
 ngOnInit(){this.api.business().subscribe({next:r=>{this.profile=r;this.loading.set(false);},error:e=>{this.error.set(apiError(e));this.loading.set(false);}});}
 save(){this.saving.set(true);this.error.set('');this.api.saveBusiness(this.profile).subscribe({next:r=>{this.profile=r;this.notice.set('Datos del gimnasio guardados. Se aplicarán a futuros comprobantes.');this.saving.set(false);},error:e=>{this.error.set(apiError(e));this.saving.set(false);}});}
}
