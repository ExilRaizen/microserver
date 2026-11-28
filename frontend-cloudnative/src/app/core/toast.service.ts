import { Injectable, signal } from '@angular/core';

export interface Toast {
  id: number;
  tipo: 'ok' | 'error' | 'info';
  texto: string;
}

/**
 * Avisos cortos en la esquina de la pantalla.
 */
@Injectable({ providedIn: 'root' })
export class ToastService {
  readonly toasts = signal<Toast[]>([]);
  private siguienteId = 1;

  ok(texto: string): void {
    this.mostrar('ok', texto);
  }

  error(texto: string): void {
    this.mostrar('error', texto, 7000);
  }

  info(texto: string): void {
    this.mostrar('info', texto);
  }

  cerrar(id: number): void {
    this.toasts.update((lista) => lista.filter((t) => t.id !== id));
  }

  private mostrar(tipo: Toast['tipo'], texto: string, duracion = 4500): void {
    const id = this.siguienteId++;
    this.toasts.update((lista) => [...lista, { id, tipo, texto }]);
    setTimeout(() => this.cerrar(id), duracion);
  }
}
