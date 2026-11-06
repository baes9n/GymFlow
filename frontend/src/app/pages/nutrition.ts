import {ModalFocus} from '../shared/modal-focus';
import {Component,inject,signal,OnInit} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {ActivatedRoute,RouterLink} from '@angular/router';
import {AuthService} from '../core/auth.service';
import {ApiService} from '../shared/api.service';
import {SearchPicker,SearchOption} from '../shared/search-picker';
import {FoodPlan,FoodMeal,TrainerRelation,apiError} from '../core/models';
@Component({standalone:true,imports:[CommonModule,FormsModule,SearchPicker,RouterLink,ModalFocus],templateUrl:'./nutrition.html'})
export class Nutrition implements OnInit{
 auth=inject(AuthService);private api=inject(ApiService);private route=inject(ActivatedRoute);
 plans=signal<FoodPlan[]>([]);clients=signal<TrainerRelation[]>([]);
 loading=signal(false);saving=signal(false);error=signal('');notice=signal('');
 selectedClient=0;day=1;dialog=signal(false);editingPlanId:number|null=null;
 readonly requestedPlanId=Number(this.route.snapshot.queryParamMap.get('plan'))||0;
 clientQuery='';editDay=1;
 private loadSequence=0;
 get selectedStudent(){return this.clients().find(c=>c.clienteId===this.selectedClient)||null;}
 get filteredClients(){const q=this.clientQuery.trim().toLocaleLowerCase();return this.clients().filter(c=>!q||`${c.clienteNombre} ${c.clienteApellido} ${c.clienteCorreo}`.toLocaleLowerCase().includes(q));}
 get editDayMeals(){return this.meals.map((m,i)=>({m,index:i})).filter(x=>x.m.dia===this.editDay);}
 // Conservar las filas y sus ngModel entre ciclos de detección de cambios.
 trackMealRow(_index:number,row:{m:FoodMeal;index:number}):FoodMeal{return row.m;}
 get planMealCount(){return this.current?.comidas.length||0;}
 get canCopyDay(){const current=this.meals.filter(m=>m.dia===this.editDay);return current.length>0 && current.every(m=>m.descripcion.trim().length>0) && this.meals.length<36;}
 copyDayToEmptyDays(){
   if(!this.canCopyDay)return;
   const source=this.meals.filter(m=>m.dia===this.editDay);
   const days=this.days.map((_,i)=>i+1).filter(d=>d!==this.editDay&&!this.meals.some(m=>m.dia===d));
   const total=source.length*days.length;
   if(!days.length){this.error.set('Todos los días tienen comidas definidas.');return;}
   if(this.meals.length+total>36){this.error.set('Se superaría el límite de 36 comidas. Copia un menor número de comidas manualmente.');return;}
   for(const d of days){for(const m of source)this.meals.push({dia:d,momento:m.momento,descripcion:m.descripcion});}
   this.error.set('');
 }
 closeEditor(){if(this.saving())return;if(window.confirm('¿Cerrar sin guardar los cambios de este plan?'))this.dialog.set(false);}

 dayCount(d:number){return (this.current?.comidas||[]).filter(m=>m.dia===d).length;}
 editDayCount(d:number){return this.meals.filter(m=>m.dia===d).length;}
 countActiveClients(){return this.clients().length;}
 addToDay(moment:'DESAYUNO'|'ALMUERZO'|'CENA'|'REFRIGERIO'='DESAYUNO') {
    if(this.meals.length<36)this.meals.push({dia:this.editDay,momento:moment,descripcion:''});
 }

 days=['Lunes','Martes','Miércoles','Jueves','Viernes','Sábado','Domingo'];
 times=['DESAYUNO','ALMUERZO','CENA','REFRIGERIO'] as const;
 titulo='Plan semanal';objetivo='';indicaciones='';
 meals:FoodMeal[]=[];
 get isCoach(){return this.auth.role()==='ENTRENADOR';}
 get options():SearchOption[]{return this.clients().map(c=>({id:c.clienteId,label:`${c.clienteNombre} ${c.clienteApellido}`,detail:c.clienteCorreo}));}
 get current(){return this.plans().find(p=>p.activo)||null;}
 get currentMeals(){return (this.current?.comidas||[]).filter(m=>m.dia===this.day);}
 get archivedPlans(){return this.plans().filter(p=>!p.activo);}
 ngOnInit(){if(this.isCoach){this.api.allTrainerClients().subscribe({
     next: clients=>{
       this.clients.set(clients);
       const candidate=Number(this.route.snapshot.queryParamMap.get('cliente'));
       if(candidate>0&&clients.some(c=>c.clienteId===candidate))this.chooseClient(candidate);
     },error:e=>this.error.set(apiError(e))
   });}else this.load();}

 chooseClient(id:number){
  if(this.dialog())return;
  this.selectedClient=id;this.day=1;this.plans.set([]);this.notice.set('');this.error.set('');
  this.loadSequence++;
  if(id)this.load();
 }
 load(){if(this.isCoach&&!this.selectedClient)return;
  const requestId=++this.loadSequence;
  this.loading.set(true);this.error.set('');
  const req=this.isCoach?this.api.trainerFoodPlans(this.selectedClient):this.api.myFoodPlans();
  req.subscribe({next:xs=>{if(requestId!==this.loadSequence)return;this.plans.set(xs);this.loading.set(false);},error:e=>{if(requestId!==this.loadSequence)return;this.loading.set(false);this.error.set(apiError(e));}});
 }
 sync(){if(!this.dialog())this.load();}
 open(){this.editingPlanId=null;this.error.set('');this.notice.set('');this.titulo='Plan semanal';this.objetivo='';this.indicaciones='';this.meals=[
  {dia:1,momento:'DESAYUNO',descripcion:''}, {dia:1,momento:'ALMUERZO',descripcion:''},{dia:1,momento:'CENA',descripcion:''}];this.editDay=1;this.dialog.set(true);}
 editPlan(p:FoodPlan){
  if(!this.isCoach||!p.activo)return;
  this.editingPlanId=p.id;this.titulo=p.titulo;this.objetivo=p.objetivo;this.indicaciones=p.indicaciones||'';
  this.meals=p.comidas.map(m=>({dia:m.dia,momento:m.momento,descripcion:m.descripcion}));this.editDay=1;
  this.error.set('');this.notice.set('');this.dialog.set(true);
 }
 deletePlan(p:FoodPlan){
  if(!this.isCoach||!this.selectedClient||this.saving())return;
  if(!window.confirm(`¿Eliminar «${p.titulo}»? Dejará de mostrarse al alumno. Esta acción no se puede deshacer desde la interfaz.`))return;
  this.saving.set(true);this.error.set('');
  this.api.deleteFoodPlan(this.selectedClient,p.id).subscribe({
   next:()=>{this.saving.set(false);this.notice.set('Plan eliminado');this.day=1;this.load();},
   error:e=>{this.saving.set(false);this.error.set(apiError(e));}
  });
 }
 add(){this.addToDay();}
 remove(i:number){this.meals.splice(i,1);}
 publish(){if(this.saving()||!this.selectedClient)return;
  if(this.titulo.trim().length<2||this.objetivo.trim().length<3||!this.meals.length||this.meals.some(m=>!m.descripcion.trim())){
    this.error.set('Completa el objetivo y todas las comidas agregadas');return;}
  this.saving.set(true);this.error.set('');
  const payload={titulo:this.titulo,objetivo:this.objetivo,indicaciones:this.indicaciones,comidas:this.meals};
  const req=this.editingPlanId!==null
    ?this.api.updateFoodPlan(this.selectedClient,this.editingPlanId,payload)
    :this.api.publishFoodPlan(this.selectedClient,payload);
  req.subscribe({
    next:()=>{this.saving.set(false);this.dialog.set(false);this.notice.set(this.editingPlanId!==null?'Plan actualizado':'Plan alimenticio publicado');this.editingPlanId=null;this.day=1;this.load();},
    error:e=>{this.saving.set(false);this.error.set(apiError(e));}});
 }
}
