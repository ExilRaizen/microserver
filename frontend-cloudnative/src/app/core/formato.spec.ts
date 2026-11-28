import { HttpErrorResponse } from '@angular/common/http';
import { fecha, mensajeError, precio } from './formato';

describe('formato', () => {
  it('muestra el motivo que manda Spring', () => {
    const err = new HttpErrorResponse({ status: 409, error: { message: "El plan 'Plan Web' no está disponible" } });
    expect(mensajeError(err)).toBe("Error 409: El plan 'Plan Web' no está disponible");
  });

  it('avisa cuando el servicio no responde', () => {
    expect(mensajeError(new HttpErrorResponse({ status: 0 }))).toBe('No se pudo conectar con el servicio');
  });

  it('formatea el precio en pesos chilenos', () => {
    expect(precio(5990)).toContain('5.990');
  });

  it('deja un guion si no hay fecha', () => {
    expect(fecha(null)).toBe('-');
  });
});
