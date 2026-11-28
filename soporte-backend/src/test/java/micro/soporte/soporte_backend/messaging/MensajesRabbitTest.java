package micro.soporte.soporte_backend.messaging;

import micro.soporte.soporte_backend.exception.MensajeInvalidoException;
import micro.soporte.soporte_backend.exception.PedidoInvalidoException;
import micro.soporte.soporte_backend.messaging.catalogo.CambioCatalogoMensaje;
import micro.soporte.soporte_backend.messaging.pedidos.PedidoCreadoMensaje;
import micro.soporte.soporte_backend.messaging.tickets.TicketCreadoMensaje;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Lectura de los mensajes de texto que llegan por las tres colas de RabbitMQ.
 */
class MensajesRabbitTest {

    @Test
    void leePedidoCreado() {
        PedidoCreadoMensaje pedido = PedidoCreadoMensaje.desdeTexto("12|ana@correo.cl|Plan Web Basico|2");
        assertEquals(12L, pedido.pedidoId());
        assertEquals("Plan Web Basico", pedido.producto());
        assertEquals(2, pedido.cantidad());
    }

    @Test
    void pedidoConCamposDeMasEsInvalido() {
        assertThrows(PedidoInvalidoException.class, () -> PedidoCreadoMensaje.desdeTexto("1|a|b|2|extra"));
    }

    @Test
    void ticketIdaYVuelta() {
        TicketCreadoMensaje original = new TicketCreadoMensaje(7L, "ana@correo.cl", "Servidor lento");
        assertEquals(original, TicketCreadoMensaje.desdeTexto(original.aTexto()));
    }

    @Test
    void ticketSinIdNumericoEsInvalido() {
        assertThrows(MensajeInvalidoException.class, () -> TicketCreadoMensaje.desdeTexto("abc|ana@correo.cl|Hola"));
    }

    @Test
    void cambioDeCatalogoTomaLaAccionDeLaRoutingKey() {
        CambioCatalogoMensaje cambio = CambioCatalogoMensaje.desde("catalogo.plan.eliminado", "3|Plan Minecraft 4GB|admin@correo.cl");
        assertEquals("eliminado", cambio.accion());
        assertEquals(3L, cambio.planId());
    }

    @Test
    void accionDesconocidaEsInvalida() {
        assertThrows(MensajeInvalidoException.class,
                () -> CambioCatalogoMensaje.desde("catalogo.plan.borrado", "3|Plan|admin"));
    }
}
