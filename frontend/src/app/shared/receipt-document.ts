import { Component, Input } from '@angular/core';
import { CommonModule } from '@angular/common';
import { Receipt } from '../core/models';

/** Vista de un documento comercial interno. No es una factura electrónica autorizada. */
@Component({
  selector: 'gf-receipt-document',
  standalone: true,
  imports: [CommonModule],
  templateUrl: './receipt-document.html'
})
export class ReceiptDocument {
  @Input({ required: true }) receipt!: Receipt;

  get paymentLabel(): string {
    switch (this.receipt.metodoPago) {
      case 'EFECTIVO': return 'Efectivo';
      case 'TARJETA_PRUEBA': return 'Tarjeta · entorno de pruebas';
      default: return 'Operación de prueba';
    }
  }
}
