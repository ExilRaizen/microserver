import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Pedido, PlanLocal } from './models';

@Injectable({ providedIn: 'root' })
export class PedidosService {
  private http = inject(HttpClient);
  private url = `${environment.apiConfig.pedidosApiUrl}/api/pedidos`;

  listar(): Observable<Pedido[]> {
    return this.http.get<Pedido[]>(this.url);
  }

  /** Pedidos guarda el pedido y lo publica en RabbitMQ y en Kafka. */
  crear(producto: string, cantidad: number): Observable<Pedido> {
    return this.http.post<Pedido>(this.url, { producto, cantidad });
  }

  /** Copia del catálogo que Pedidos arma leyendo el tópico "catalogo.planes". */
  catalogoLocal(): Observable<PlanLocal[]> {
    return this.http.get<PlanLocal[]>(`${this.url}/catalogo-local`);
  }
}
