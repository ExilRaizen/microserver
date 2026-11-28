import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { forkJoin, of } from 'rxjs';
import { catchError } from 'rxjs/operators';

import { fecha, precio } from '../../core/formato';
import { EstadisticaCliente, EstadisticaPlan, PlanLocal } from '../../core/models';
import { PedidosService } from '../../core/pedidos.service';
import { SoporteService } from '../../core/soporte.service';

@Component({
  selector: 'app-analitica',
  templateUrl: './analitica.html'
})
export class Analitica implements OnInit {
  private soporteService = inject(SoporteService);
  private pedidosService = inject(PedidosService);
  fecha = fecha;
  precio = precio;

  cargando = signal(true);
  porPlan = signal<EstadisticaPlan[] | null>(null);
  porCliente = signal<EstadisticaCliente[] | null>(null);
  catalogoLocal = signal<PlanLocal[] | null>(null);

  planesOrdenados = computed(() => [...(this.porPlan() ?? [])].sort((a, b) => b.unidadesVendidas - a.unidadesVendidas));
  maximo = computed(() => Math.max(1, ...this.planesOrdenados().map((p) => p.unidadesVendidas)));
  totalUnidades = computed(() => this.planesOrdenados().reduce((s, p) => s + p.unidadesVendidas, 0));
  totalPedidos = computed(() => this.planesOrdenados().reduce((s, p) => s + p.totalPedidos, 0));

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    forkJoin({
      planes: this.soporteService.analiticaPlanes().pipe(catchError(() => of(null))),
      clientes: this.soporteService.analiticaClientes().pipe(catchError(() => of(null))),
      local: this.pedidosService.catalogoLocal().pipe(catchError(() => of(null)))
    }).subscribe((r) => {
      this.porPlan.set(r.planes);
      this.porCliente.set(r.clientes ? [...r.clientes].sort((a, b) => b.unidadesCompradas - a.unidadesCompradas) : null);
      this.catalogoLocal.set(r.local);
      this.cargando.set(false);
    });
  }

  ancho(valor: number): number {
    return Math.round((valor / this.maximo()) * 100);
  }
}
