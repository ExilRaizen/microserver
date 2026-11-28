import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { AuthService } from '../../core/auth.service';
import { CatalogoService } from '../../core/catalogo.service';
import { fecha, mensajeError, precio } from '../../core/formato';
import { Notificacion, Pedido, Plan } from '../../core/models';
import { PedidosService } from '../../core/pedidos.service';
import { SoporteService } from '../../core/soporte.service';
import { ToastService } from '../../core/toast.service';

@Component({
  selector: 'app-pedidos',
  imports: [FormsModule],
  templateUrl: './pedidos.html'
})
export class Pedidos implements OnInit {
  private pedidosService = inject(PedidosService);
  private catalogoService = inject(CatalogoService);
  private soporteService = inject(SoporteService);
  private toast = inject(ToastService);
  auth = inject(AuthService);
  fecha = fecha;
  precio = precio;

  // Llega desde el botón "Pedir" del catálogo (?plan=...)
  plan = input<string>();

  planes = signal<Plan[]>([]);
  pedidos = signal<Pedido[]>([]);
  notificaciones = signal<Notificacion[]>([]);
  cargando = signal(true);
  enviando = signal(false);
  soloMios = signal(true);
  resultado = signal<{ tipo: 'ok' | 'error'; texto: string } | null>(null);

  producto = '';
  cantidad = 1;

  planSeleccionado = computed(() => this.planes().find((p) => p.nombre === this.productoSel()));
  private productoSel = signal('');

  pedidosVisibles = computed(() => {
    const lista = [...this.pedidos()].sort((a, b) => b.id - a.id);
    return this.soloMios() ? lista.filter((p) => p.clienteEmail === this.auth.email()) : lista;
  });

  ngOnInit(): void {
    this.catalogoService.listar().subscribe({
      next: (planes) => {
        this.planes.set([...planes].sort((a, b) => a.id - b.id));
        const inicial = this.plan() ?? planes.find((p) => p.disponible && p.stock > 0)?.nombre ?? '';
        this.seleccionar(inicial);
      },
      error: (err) => this.toast.error(mensajeError(err))
    });
    this.cargarPedidos();
    this.cargarNotificaciones();
  }

  seleccionar(nombre: string): void {
    this.producto = nombre;
    this.productoSel.set(nombre);
  }

  cargarPedidos(): void {
    this.pedidosService.listar().subscribe({
      next: (pedidos) => {
        this.pedidos.set(pedidos);
        this.cargando.set(false);
      },
      error: (err) => {
        this.toast.error(mensajeError(err));
        this.cargando.set(false);
      }
    });
  }

  cargarNotificaciones(): void {
    this.soporteService.notificaciones().subscribe({
      next: (n) => this.notificaciones.set(n),
      error: () => this.notificaciones.set([])
    });
  }

  crear(): void {
    this.enviando.set(true);
    this.resultado.set(null);
    this.pedidosService.crear(this.producto, this.cantidad).subscribe({
      next: (pedido) => {
        this.resultado.set({
          tipo: 'ok',
          texto: `Pedido #${pedido.id} creado. Se publicó en RabbitMQ (notificación) y en Kafka (stock y analítica).`
        });
        this.enviando.set(false);
        this.cargarPedidos();
        // La notificación y el stock se actualizan de forma asíncrona: se vuelven a consultar en un momento
        setTimeout(() => {
          this.cargarNotificaciones();
          this.catalogoService.listar().subscribe((planes) => this.planes.set([...planes].sort((a, b) => a.id - b.id)));
        }, 1500);
      },
      error: (err) => {
        this.resultado.set({ tipo: 'error', texto: mensajeError(err) });
        this.enviando.set(false);
      }
    });
  }
}
