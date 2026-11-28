import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';

import { environment } from '../../environments/environment';
import { Plan, PlanRequest } from './models';

@Injectable({ providedIn: 'root' })
export class CatalogoService {
  private http = inject(HttpClient);
  private url = `${environment.apiConfig.catalogoApiUrl}/api/catalogo`;

  listar(): Observable<Plan[]> {
    return this.http.get<Plan[]>(this.url);
  }

  crear(plan: PlanRequest): Observable<Plan> {
    return this.http.post<Plan>(this.url, plan);
  }

  actualizar(id: number, plan: PlanRequest): Observable<Plan> {
    return this.http.put<Plan>(`${this.url}/${id}`, plan);
  }

  eliminar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.url}/${id}`);
  }
}
