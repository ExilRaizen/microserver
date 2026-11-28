import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';

import { fecha, mensajeError } from '../../core/formato';
import { Ticket } from '../../core/models';
import { SoporteService } from '../../core/soporte.service';
import { ToastService } from '../../core/toast.service';

@Component({
  selector: 'app-soporte',
  imports: [FormsModule],
  templateUrl: './soporte.html'
})
export class Soporte implements OnInit {
  private soporteService = inject(SoporteService);
  private toast = inject(ToastService);
  fecha = fecha;

  tickets = signal<Ticket[]>([]);
  cargando = signal(true);
  enviando = signal(false);
  seleccionado = signal<Ticket | null>(null);
  // Tickets creados en esta sesión: mientras no tengan prioridad, se muestran como "Asignando…"
  private recientes = new Set<number>();

  asunto = '';
  mensaje = '';

  ngOnInit(): void {
    this.cargar();
  }

  cargar(): void {
    this.soporteService.tickets().subscribe({
      next: (t) => {
        this.tickets.set(t);
        this.cargando.set(false);
        const sel = this.seleccionado();
        if (sel) {
          this.seleccionado.set(t.find((x) => x.id === sel.id) ?? null);
        }
      },
      error: (err) => {
        this.toast.error(mensajeError(err));
        this.cargando.set(false);
      }
    });
  }

  crear(): void {
    this.enviando.set(true);
    this.soporteService.crearTicket(this.asunto, this.mensaje).subscribe({
      next: (ticket) => {
        this.recientes.add(ticket.id);
        this.toast.ok(`Ticket #${ticket.id} creado. La prioridad la asigna RabbitMQ en unos segundos.`);
        this.asunto = '';
        this.mensaje = '';
        this.enviando.set(false);
        this.cargar();
        // La prioridad se asigna de forma asíncrona en "tickets.queue"
        setTimeout(() => this.cargar(), 1500);
        setTimeout(() => this.cargar(), 4000);
      },
      error: (err) => {
        this.toast.error(mensajeError(err));
        this.enviando.set(false);
      }
    });
  }

  /** Los tickets anteriores a la cola de prioridad nunca pasaron por ella: quedan sin prioridad. */
  etiquetaPrioridad(t: Ticket): string {
    if (t.prioridad) {
      return t.prioridad;
    }
    return this.recientes.has(t.id) ? 'Asignando…' : 'Sin prioridad';
  }

  claseprioridad(t: Ticket): string {
    switch (t.prioridad) {
      case 'ALTA':
        return 'badge-rojo';
      case 'MEDIA':
        return 'badge-amarillo';
      case 'BAJA':
        return 'badge-verde';
      default:
        return 'badge-gris';
    }
  }
}
