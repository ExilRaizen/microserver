import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';

import { CatalogoService } from '../../core/catalogo.service';
import { mensajeError, precio } from '../../core/formato';
import { Plan, PlanRequest } from '../../core/models';
import { ToastService } from '../../core/toast.service';

const PLAN_VACIO: PlanRequest = {
  nombre: '',
  tipoServidor: 'Minecraft',
  ram: 4,
  slots: 10,
  precio: 4990,
  disponible: true,
  stock: 10
};

@Component({
  selector: 'app-catalogo',
  imports: [FormsModule],
  templateUrl: './catalogo.html'
})
export class Catalogo implements OnInit {
  private catalogoService = inject(CatalogoService);
  private toast = inject(ToastService);
  private router = inject(Router);
  precio = precio;

  planes = signal<Plan[]>([]);
  cargando = signal(true);
  error = signal('');

  administrar = signal(false);
  editandoId = signal<number | null>(null);
  formularioAbierto = signal(false);
  guardando = signal(false);
  form: PlanRequest = { ...PLAN_VACIO };

  readonly tipos = ['Minecraft', 'Web', 'FiveM', 'Discord Bot', 'VPS'];

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.cargando.set(true);
    this.catalogoService.listar().subscribe({
      next: (planes) => {
        this.planes.set([...planes].sort((a, b) => a.id - b.id));
        this.error.set('');
        this.cargando.set(false);
      },
      error: (err) => {
        this.error.set(mensajeError(err));
        this.cargando.set(false);
      }
    });
  }

  pedir(plan: Plan): void {
    this.router.navigate(['/pedidos'], { queryParams: { plan: plan.nombre } });
  }

  nuevo(): void {
    this.form = { ...PLAN_VACIO };
    this.editandoId.set(null);
    this.formularioAbierto.set(true);
  }

  editar(plan: Plan): void {
    const { id, ...datos } = plan;
    this.form = { ...datos };
    this.editandoId.set(id);
    this.formularioAbierto.set(true);
  }

  cancelar(): void {
    this.formularioAbierto.set(false);
  }

  guardar(): void {
    this.guardando.set(true);
    const id = this.editandoId();
    const peticion = id === null
      ? this.catalogoService.crear(this.form)
      : this.catalogoService.actualizar(id, this.form);

    peticion.subscribe({
      next: (plan) => {
        this.toast.ok(`Plan "${plan.nombre}" guardado. El cambio viaja por Kafka a Pedidos y por RabbitMQ a la auditoría.`);
        this.guardando.set(false);
        this.formularioAbierto.set(false);
        this.cargar();
      },
      error: (err) => {
        this.toast.error(mensajeError(err));
        this.guardando.set(false);
      }
    });
  }

  eliminar(plan: Plan): void {
    if (!confirm(`¿Eliminar el plan "${plan.nombre}"?`)) {
      return;
    }
    this.catalogoService.eliminar(plan.id).subscribe({
      next: () => {
        this.toast.ok(`Plan "${plan.nombre}" eliminado.`);
        this.cargar();
      },
      error: (err) => this.toast.error(mensajeError(err))
    });
  }

  porcentajeStock(plan: Plan): number {
    return Math.min(100, Math.round((plan.stock / 10) * 100));
  }
}
