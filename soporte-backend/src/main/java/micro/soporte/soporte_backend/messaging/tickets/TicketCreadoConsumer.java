package micro.soporte.soporte_backend.messaging.tickets;

import com.rabbitmq.client.Channel;
import micro.soporte.soporte_backend.config.RabbitListenerConfig;
import micro.soporte.soporte_backend.config.RabbitMQConfig;
import micro.soporte.soporte_backend.exception.MensajeInvalidoException;
import micro.soporte.soporte_backend.model.Ticket;
import micro.soporte.soporte_backend.service.TicketService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Consumidor de "tickets.queue": le asigna la prioridad a cada ticket nuevo.
 *
 * Mismo manejo que los pedidos:
 * - Procesado bien                 -> ACK
 * - Mensaje inválido               -> NACK sin reencolar -> tickets.dlq
 * - Error técnico, primer intento  -> NACK reencolando
 * - Error técnico, ya reintentado  -> NACK sin reencolar -> tickets.dlq
 */
@Component
public class TicketCreadoConsumer {

    private static final Logger log = LoggerFactory.getLogger(TicketCreadoConsumer.class);

    private final TicketService ticketService;

    public TicketCreadoConsumer(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @RabbitListener(
            id = RabbitMQConfig.TICKETS_LISTENER_ID,
            queues = RabbitMQConfig.TICKETS_QUEUE,
            containerFactory = RabbitListenerConfig.MANUAL_ACK_FACTORY
    )
    public void recibirTicketCreado(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        boolean esReintento = Boolean.TRUE.equals(message.getMessageProperties().getRedelivered());
        String contenido = new String(message.getBody(), StandardCharsets.UTF_8);

        try {
            TicketCreadoMensaje evento = TicketCreadoMensaje.desdeTexto(contenido);
            Ticket ticket = ticketService.asignarPrioridad(evento.ticketId());
            channel.basicAck(deliveryTag, false);
            log.info("[ACK] Ticket #{} recibido por '{}', prioridad asignada: {}",
                    ticket.getId(), message.getMessageProperties().getReceivedRoutingKey(), ticket.getPrioridad());
        } catch (MensajeInvalidoException e) {
            channel.basicNack(deliveryTag, false, false);
            log.warn("[NACK -> DLQ] Ticket inválido: {} | mensaje: '{}'", e.getMessage(), contenido);
        } catch (Exception e) {
            if (!esReintento) {
                channel.basicNack(deliveryTag, false, true);
                log.warn("[NACK -> REINTENTO] Error técnico, se reintenta una vez: {}", e.getMessage());
            } else {
                channel.basicNack(deliveryTag, false, false);
                log.error("[NACK -> DLQ] Falló también el reintento: {} | mensaje: '{}'", e.getMessage(), contenido);
            }
        }
    }
}
