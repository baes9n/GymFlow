export interface AccessCredential { imagenBase64: string; expiraEn: string; duracionSegundos: number; }
export interface AccessTerminal { id:number; nombre:string; activa:boolean; creadaEn:string; ultimoUsoEn:string|null; }
export interface CreatedTerminal {terminal:AccessTerminal; claveUnaSolaVez:string;}
export interface AccessResult {estado:'AUTORIZADO';nombreCliente:string;fechaHora:string;asistenciaId:number;}
