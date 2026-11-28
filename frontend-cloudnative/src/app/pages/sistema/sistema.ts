import { Component, OnInit, inject, signal } from '@angular/core';
import { forkJoin, of } from 'rxjs';
import { catchError, map, switchMap } from 'rxjs/operators';

import { fecha } from '../../core/formato';
import { Auditoria, ColaInfo, GrupoDetalle, TopicResumen } from '../../core/models';
import { SistemaService } from '../../core/sistema.service';
import { SoporteService } from '../../core/soporte.service';

interface FlujoRabbit {
  nombre: string;
  exchange: string;
  routing: string;
  cola: string;
  dlq: string;
}

@Component({
  selector: 'app-sistema',
  templateUrl: './sistema.html'
})
export class Sistema implements OnInit {
  private sistemaService = inject(SistemaService);
  private soporteService = inject(SoporteService);
  fecha = fecha;

  // Los tres flujos de RabbitMQ, cada uno con su DLQ
  readonly flujos: FlujoRabbit[] = [
    { nombre: 'Pedido creado', exchange: 'pedidos.exchange (direct)', routing: 'pedido.creado', cola: 'pedidos.creados.queue', dlq: 'pedidos.creados.dlq' },
    { nombre: 'Ticket creado', exchange: 'microservers.topic (topic)', routing: 'soporte.ticket.*', cola: 'tickets.queue', dlq: 'tickets.dlq' },
    { nombre: 'Cambio en catálogo', exchange: 'microservers.topic (topic)', routing: 'catalogo.plan.*', cola: 'catalogo.cambios.queue', dlq: 'catalogo.cambios.dlq' }
  ];

  cargando = signal(true);
  colas = signal<Record<string, ColaInfo | null>>({});
  topics = signal<TopicResumen[] | null>(null);
  grupos = signal<GrupoDetalle[] | null>(null);
  auditoria = signal<Auditoria[] | null>(null);

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    const nombresColas = this.flujos.flatMap((f) => [f.cola, f.dlq]);

    forkJoin({
      colas: forkJoin(nombresColas.map((n) => this.sistemaService.cola(n).pipe(catchError(() => of(null))))),
      topics: this.sistemaService.topics().pipe(catchError(() => of(null))),
      grupos: this.sistemaService.grupos().pipe(
        switchMap((grupos) =>
          grupos.length === 0
            ? of([] as GrupoDetalle[])
            : forkJoin(grupos.map((g) => this.sistemaService.grupo(g.grupoId).pipe(catchError(() => of(null)))))
        ),
        map((detalles) => detalles.filter((d): d is GrupoDetalle => d !== null)),
        catchError(() => of(null))
      ),
      auditoria: this.soporteService.auditoria().pipe(catchError(() => of(null)))
    }).subscribe((r) => {
      const colas: Record<string, ColaInfo | null> = {};
      nombresColas.forEach((n, i) => (colas[n] = r.colas[i]));
      this.colas.set(colas);
      this.topics.set(r.topics ? r.topics.filter((t) => !t.nombre.startsWith('_')) : null);
      this.grupos.set(r.grupos ? [...r.grupos].sort((a, b) => a.grupoId.localeCompare(b.grupoId)) : null);
      this.auditoria.set(r.auditoria);
      this.cargando.set(false);
    });
  }

  cola(nombre: string): ColaInfo | null {
    return this.colas()[nombre] ?? null;
  }
}
