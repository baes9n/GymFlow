import { Plan } from '../core/models';
export function quoteUi(plan:Plan|null|undefined,months:number):number{
 if(!plan) return 0;
 if(plan.nivel==='LEGACY') return Number(plan.precioUsd);
 const discount=months===3?0.95:months===12?0.85:1;
 return Math.round((Number(plan.precioUsd)*months*discount+Number.EPSILON)*100)/100;
}
export function tierOrder(tier:string|null|undefined):number{
 return tier==='BASIC'?1:tier==='PLUS'||tier==='LEGACY'?2:tier==='PREMIUM'?3:0;
}
export function tierBenefits(tier:string):string[]{
 if(tier==='BASIC') return ['Acceso al gimnasio y QR','Historial de asistencias'];
 if(tier==='PLUS') return ['Todo lo de Basic','Entrenador asignado','Rutinas personalizadas','Registro de progreso'];
 if(tier==='PREMIUM') return ['Todo lo de Plus','Evaluaciones individuales','Plan alimenticio semanal creado por tu entrenador'];
 return ['Acceso según condiciones del plan anterior'];
}
