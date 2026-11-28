import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Auditoria, EstadisticaCliente, EstadisticaPlan, Notificacion, Ticket } from './models';

@Injectable({ providedIn: 'root' })
export class SoporteService {
  private http = inject(HttpClient);
  private base = environment.apiConfig.soporteApiUrl;

  tickets(): Observable<Ticket[]> {
    return this.http.get<Ticket[]>(`${this.base}/api/soporte`);
  }

  /** Soporte guarda el ticket y lo publica en el exchange topic; la prioridad llega después. */
  crearTicket(asunto: string, mensaje: string): Observable<Ticket> {
    return this.http.post<Ticket>(`${this.base}/api/soporte`, { asunto, mensaje });
  }

  notificaciones(): Observable<Notificacion[]> {
    return this.http.get<Notificacion[]>(`${this.base}/api/soporte/notificaciones`);
  }

  auditoria(): Observable<Auditoria[]> {
    return this.http.get<Auditoria[]>(`${this.base}/api/soporte/auditoria`);
  }

  analiticaPlanes(): Observable<EstadisticaPlan[]> {
    return this.http.get<EstadisticaPlan[]>(`${this.base}/api/analitica/planes`);
  }

  analiticaClientes(): Observable<EstadisticaCliente[]> {
    return this.http.get<EstadisticaCliente[]>(`${this.base}/api/analitica/clientes`);
  }
}
