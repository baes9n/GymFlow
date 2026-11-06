import {Component,OnInit,inject,signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {RouterLink,ActivatedRoute} from '@angular/router';
import {ApiService} from '../shared/api.service';
import {PremiumAttention,MyMembership,apiError} from '../core/models';
@Component({standalone:true,imports:[CommonModule,RouterLink],templateUrl:'./premium.html'})
export class Premium implements OnInit {
 private api=inject(ApiService);private route=inject(ActivatedRoute);
 readonly selectedAttentionId=Number(this.route.snapshot.queryParamMap.get('cita'))||0;
 membership=signal<MyMembership|null>(null);
 entries=signal<PremiumAttention[]>([]);
 loading=signal(true);error=signal('');
 ngOnInit(){this.reload();}
 reload(){if(this.loading())this.loading.set(true);this.error.set('');
  this.api.membership().subscribe({next:m=>{this.membership.set(m);this.loading.set(false);},error:e=>{this.error.set(apiError(e));this.loading.set(false);}});
  this.api.myPremium().subscribe({next:r=>this.entries.set(r),error:e=>this.error.set(apiError(e))});
 }
 get evaluations(){return this.entries().filter(x=>x.tipo==='EVALUACION');}
 get sessions(){return this.entries().filter(x=>x.tipo==='SESION_PERSONAL');}
 get isPremium(){const m=this.membership()?.membresia;return m?.estado==='ACTIVA'&&m.nivelContratado==='PREMIUM';}
}
