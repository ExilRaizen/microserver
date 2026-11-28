package micro.soporte.soporte_backend.messaging.tickets;

import micro.soporte.soporte_backend.config.RabbitMQConfig;
import micro.soporte.soporte_backend.model.Ticket;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.stereotype.Component;

/**
 * Publica en el exchange topic "microservers.topic" cada ticket que crea un usuario.
 * La routing key "soporte.ticket.creado" calza con el patrón "soporte.ticket.*" de "tickets.queue".
 */
@Component
public class TicketEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(TicketEventPublisher.class);

    private final AmqpTemplate amqpTemplate;

    public TicketEventPublisher(AmqpTemplate amqpTemplate) {
        this.amqpTemplate = amqpTemplate;
    }

    /**
     * Si RabbitMQ falla, el ticket ya quedó guardado: solo se registra el error
     * y el ticket queda sin prioridad asignada.
     */
    public void publicarTicketCreado(Ticket ticket) {
        TicketCreadoMensaje mensaje = new TicketCreadoMensaje(ticket.getId(), ticket.getClienteEmail(), ticket.getAsunto());
        try {
            amqpTemplate.convertAndSend(RabbitMQConfig.MICROSERVERS_TOPIC,
                    RabbitMQConfig.TICKET_CREADO_ROUTING_KEY, mensaje.aTexto());
            log.info("[RABBITMQ] Ticket #{} publicado en {} con routing key '{}'",
                    ticket.getId(), RabbitMQConfig.MICROSERVERS_TOPIC, RabbitMQConfig.TICKET_CREADO_ROUTING_KEY);
        } catch (RuntimeException e) {
            log.error("[RABBITMQ] No se pudo publicar el ticket #{}: {}", ticket.getId(), e.getMessage());
        }
    }
}
