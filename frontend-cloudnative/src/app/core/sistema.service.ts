import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { ColaInfo, GrupoDetalle, GrupoResumen, TopicResumen } from './models';

/**
 * Administración de Kafka y RabbitMQ, expuesta por Soporte.
 */
@Injectable({ providedIn: 'root' })
export class SistemaService {
  private http = inject(HttpClient);
  private base = environment.apiConfig.soporteApiUrl;

  topics(): Observable<TopicResumen[]> {
    return this.http.get<TopicResumen[]>(`${this.base}/api/kafka/topics`);
  }

  grupos(): Observable<GrupoResumen[]> {
    return this.http.get<GrupoResumen[]>(`${this.base}/api/kafka/consumer-groups`);
  }

  grupo(id: string): Observable<GrupoDetalle> {
    return this.http.get<GrupoDetalle>(`${this.base}/api/kafka/consumer-groups/${encodeURIComponent(id)}`);
  }

  cola(nombre: string): Observable<ColaInfo> {
    return this.http.get<ColaInfo>(`${this.base}/api/rabbitmq/queues/${encodeURIComponent(nombre)}`);
  }
}
