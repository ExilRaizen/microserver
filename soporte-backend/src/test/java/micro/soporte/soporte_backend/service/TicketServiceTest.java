package micro.soporte.soporte_backend.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TicketServiceTest {

    @Test
    void servidorCaidoEsPrioridadAlta() {
        assertEquals(TicketService.PRIORIDAD_ALTA,
                TicketService.calcularPrioridad("Mi servidor está caído", "No puedo entrar desde ayer"));
    }

    @Test
    void temasDePagoSonPrioridadMedia() {
        assertEquals(TicketService.PRIORIDAD_MEDIA,
                TicketService.calcularPrioridad("Consulta", "Tengo una duda con la factura de este mes"));
    }

    @Test
    void consultaGeneralEsPrioridadBaja() {
        assertEquals(TicketService.PRIORIDAD_BAJA,
                TicketService.calcularPrioridad("Consulta", "¿Puedo cambiar el nombre de mi servidor?"));
    }

    @Test
    void noDistingueMayusculas() {
        assertEquals(TicketService.PRIORIDAD_ALTA, TicketService.calcularPrioridad("URGENTE", null));
    }
}
