import {Component,ElementRef,ViewChild,OnDestroy,inject,signal} from '@angular/core';
import {CommonModule} from '@angular/common';
import {FormsModule} from '@angular/forms';
import {RouterLink} from '@angular/router';
import {BrowserQRCodeReader} from '@zxing/browser';
import {ApiService} from '../shared/api.service';
import {apiError} from '../core/models';
import {AccessResult} from '../core/access.models';

const KEY='gymflow_terminal_key';
@Component({standalone:true,imports:[CommonModule,FormsModule,RouterLink],templateUrl:'./access-kiosk.html'})
export class AccessKiosk implements OnDestroy {
 private api=inject(ApiService);
 @ViewChild('camera') camera?:ElementRef<HTMLVideoElement>;
 key=signal(sessionStorage.getItem(KEY)||'');keyInput='';active=signal(false);processing=signal(false);
 status=signal<'idle'|'success'|'error'>('idle');message=signal('');result=signal<AccessResult|null>(null);
 private scanner:{stop():void}|null=null;
 private reader=new BrowserQRCodeReader();
 private disposed=false;
 connect(){const key=this.keyInput.trim();if(!/^GFT-[A-Za-z0-9_-]{40,50}$/.test(key)){this.message.set('Introduce la clave completa de la terminal.');return;}
  sessionStorage.setItem(KEY,key);this.key.set(key);this.keyInput='';this.message.set('');}
 unpair(){this.stop();sessionStorage.removeItem(KEY);this.key.set('');this.message.set('');this.status.set('idle');}
 async start(){if(!this.key()||this.active())return;this.status.set('idle');this.message.set('');this.result.set(null);this.active.set(true);
  // Tras cambiar la señal, el video se mantiene en DOM por tener *ngIf ligado al emparejamiento.
  await new Promise<void>(resolve=>setTimeout(resolve,0));
  try{
    const el=this.camera?.nativeElement;if(!el)throw Error('No hay una cámara disponible.');
    const controls=await this.reader.decodeFromVideoDevice(undefined,el,(decoded)=>{
      if(!decoded||this.processing()||!this.active())return;
      const raw=decoded.getText();if(!raw.startsWith('GF1-'))return;
      this.process(raw);
    });
    if(this.disposed||!this.active())controls.stop();else this.scanner=controls;
  }catch(e){this.stop();this.status.set('error');this.message.set('No se pudo abrir la cámara. Revisa sus permisos y usa HTTPS o localhost.');}
 }
 private process(raw:string){this.processing.set(true);this.stop();
   this.api.scanQr(raw,this.key()).subscribe({next:r=>{this.result.set(r);this.status.set('success');this.message.set('Ingreso registrado');this.processing.set(false);this.beep();},
     error:e=>{this.status.set('error');this.message.set(apiError(e));this.processing.set(false);}});
 }
 private beep(){try{const ctx=new AudioContext();const osc=ctx.createOscillator();const gain=ctx.createGain();osc.connect(gain);gain.connect(ctx.destination);
  osc.frequency.value=880;gain.gain.setValueAtTime(.05,ctx.currentTime);gain.gain.exponentialRampToValueAtTime(.001,ctx.currentTime+.18);
  osc.start();osc.stop(ctx.currentTime+.18);osc.onended=()=>{void ctx.close();};}catch{/* audio opcional */}}
 stop(){this.active.set(false);this.scanner?.stop();this.scanner=null;}
 ngOnDestroy(){this.disposed=true;this.stop();}
}
