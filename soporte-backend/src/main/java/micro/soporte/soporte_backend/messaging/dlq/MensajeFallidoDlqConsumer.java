package micro.soporte.soporte_backend.messaging.dlq;

import com.rabbitmq.client.Channel;
import micro.soporte.soporte_backend.config.RabbitListenerConfig;
import micro.soporte.soporte_backend.config.RabbitMQConfig;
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
 * Consumidor de las DLQ de los flujos de tickets y catálogo.
 *
 * Registra en los logs cada mensaje que no se pudo procesar, de qué cola venía,
 * y crea un ticket de sistema para que soporte lo revise.
 */
@Component
public class MensajeFallidoDlqConsumer {

    private static final Logger log = LoggerFactory.getLogger(MensajeFallidoDlqConsumer.class);
    private static final long ESPERA_ANTES_DE_REINTENTAR_MS = 5000;

    private final TicketService ticketService;

    public MensajeFallidoDlqConsumer(TicketService ticketService) {
        this.ticketService = ticketService;
    }

    @RabbitListener(
            id = RabbitMQConfig.MENSAJES_FALLIDOS_LISTENER_ID,
            queues = {RabbitMQConfig.TICKETS_DLQ, RabbitMQConfig.CATALOGO_CAMBIOS_DLQ},
            containerFactory = RabbitListenerConfig.MANUAL_ACK_FACTORY
    )
    public void recibirMensajeFallido(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        String cola = message.getMessageProperties().getConsumerQueue();
        String contenido = new String(message.getBody(), StandardCharsets.UTF_8);

        log.error("[DLQ] Mensaje no procesado en {}: '{}'", cola, contenido);
        try {
            Ticket ticket = ticketService.crearTicketPorMensajeFallido(cola, contenido);
            channel.basicAck(deliveryTag, false);
            log.info("[DLQ -> TICKET] Ticket #{} creado para revisar el mensaje de {}", ticket.getId(), cola);
        } catch (Exception e) {
            // Si no se pudo crear el ticket, el mensaje vuelve a su DLQ para no perderlo
            log.error("[DLQ] No se pudo crear el ticket, el mensaje se mantiene en {}: {}", cola, e.getMessage());
            esperar();
            channel.basicNack(deliveryTag, false, true);
        }
    }

    private void esperar() {
        try {
            Thread.sleep(ESPERA_ANTES_DE_REINTENTAR_MS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
