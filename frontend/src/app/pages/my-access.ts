import { Component, inject, signal, OnInit, OnDestroy } from '@angular/core';
import { CommonModule } from '@angular/common';
import { RouterLink } from '@angular/router';
import { ApiService } from '../shared/api.service';
import { AccessCredential } from '../core/access.models';
import { apiError } from '../core/models';

@Component({standalone:true,imports:[CommonModule,RouterLink],templateUrl:'./my-access.html'})
export class MyAccess implements OnInit,OnDestroy {
  private readonly api=inject(ApiService);
  credential=signal<AccessCredential|null>(null);
  message=signal('');loading=signal(false);seconds=signal(0);
  private refreshTimer:ReturnType<typeof setInterval>|null=null;
  private tickTimer:ReturnType<typeof setInterval>|null=null;
  private expiryMs=0;
  ngOnInit(){this.generate();this.refreshTimer=setInterval(()=>this.generate(),28000);this.tickTimer=setInterval(()=>this.tick(),1000);}
  ngOnDestroy(){if(this.refreshTimer)clearInterval(this.refreshTimer);if(this.tickTimer)clearInterval(this.tickTimer);}
  generate(){if(this.loading())return;this.loading.set(true);this.message.set('');
    this.api.issueQr().subscribe({next:q=>{this.credential.set(q);this.expiryMs=new Date(q.expiraEn).getTime();this.tick();this.loading.set(false);},
      error:e=>{this.credential.set(null);this.message.set(apiError(e));this.loading.set(false);}});
  }
  private tick(){this.seconds.set(Math.max(0,Math.ceil((this.expiryMs-Date.now())/1000)));}
  get qrSrc(){return this.credential()?'data:image/png;base64,'+this.credential()!.imagenBase64:'';}
}
