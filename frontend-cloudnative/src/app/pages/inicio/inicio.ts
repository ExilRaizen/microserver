import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

import { AuthService } from '../../core/auth.service';
import { CatalogoService } from '../../core/catalogo.service';
import { fecha } from '../../core/formato';
import { Notificacion, Pedido, Plan, Ticket } from '../../core/models';
import { PedidosService } from '../../core/pedidos.service';
import { SoporteService } from '../../core/soporte.service';

@Component({
  selector: 'app-inicio',
  imports: [RouterLink],
  templateUrl: './inicio.html'
})
export class Inicio implements OnInit {
  private catalogoService = inject(CatalogoService);
  private pedidosService = inject(PedidosService);
  private soporteService = inject(SoporteService);
  auth = inject(AuthService);
  fecha = fecha;

  cargando = signal(true);
  planes = signal<Plan[] | null>(null);
  pedidos = signal<Pedido[] | null>(null);
  tickets = signal<Ticket[] | null>(null);
  notificaciones = signal<Notificacion[] | null>(null);

  planesDisponibles = computed(() => this.planes()?.filter((p) => p.disponible).length ?? null);
  misPedidos = computed(() => this.pedidos()?.filter((p) => p.clienteEmail === this.auth.email()) ?? null);
  ticketsAbiertos = computed(() => this.tickets()?.filter((t) => t.estado === 'ABIERTO').length ?? null);
  ultimosPedidos = computed(() => [...(this.misPedidos() ?? [])].sort((a, b) => b.id - a.id).slice(0, 5));

  ngOnInit(): void {
    // Cada microservicio se consulta por separado: si uno no responde, el resto igual se muestra
    forkJoin({
      planes: this.catalogoService.listar().pipe(catchError(() => of(null))),
      pedidos: this.pedidosService.listar().pipe(catchError(() => of(null))),
      tickets: this.soporteService.tickets().pipe(catchError(() => of(null))),
      notificaciones: this.soporteService.notificaciones().pipe(catchError(() => of(null)))
    }).subscribe((r) => {
      this.planes.set(r.planes);
      this.pedidos.set(r.pedidos);
      this.tickets.set(r.tickets);
      this.notificaciones.set(r.notificaciones);
      this.cargando.set(false);
    });
  }

  primerNombre(): string {
    return this.auth.nombre().split(' ')[0];
  }
}
