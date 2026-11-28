import { HttpErrorResponse } from '@angular/common/http';

/**
 * Deja solo el motivo del error: "message" en las respuestas de Spring
 * y "detalles" en las de Soporte (ErrorResponse).
 */
export function mensajeError(err: unknown): string {
  if (!(err instanceof HttpErrorResponse)) {
    return 'Ocurrió un error inesperado';
  }
  if (err.status === 0) {
    return 'No se pudo conectar con el servicio';
  }
  const cuerpo = err.error;
  const motivo = cuerpo?.detalles?.join(', ') ?? cuerpo?.message ?? cuerpo?.error ?? err.statusText;
  return `Error ${err.status}: ${motivo}`;
}

const pesos = new Intl.NumberFormat('es-CL', { style: 'currency', currency: 'CLP', maximumFractionDigits: 0 });

export function precio(valor: number | null | undefined): string {
  return valor == null ? '-' : pesos.format(valor);
}

export function fecha(valor: string | null | undefined): string {
  if (!valor) {
    return '-';
  }
  const d = new Date(valor);
  return isNaN(d.getTime()) ? valor : d.toLocaleString('es-CL', { dateStyle: 'short', timeStyle: 'short' });
}
