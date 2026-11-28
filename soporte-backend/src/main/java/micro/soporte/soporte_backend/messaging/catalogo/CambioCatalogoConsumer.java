package micro.soporte.soporte_backend.messaging.catalogo;

import com.rabbitmq.client.Channel;
import micro.soporte.soporte_backend.config.RabbitListenerConfig;
import micro.soporte.soporte_backend.config.RabbitMQConfig;
import micro.soporte.soporte_backend.exception.MensajeInvalidoException;
import micro.soporte.soporte_backend.model.AuditoriaCatalogo;
import micro.soporte.soporte_backend.service.AuditoriaService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Consumidor de "catalogo.cambios.queue": registra en la auditoría cada cambio
 * que un administrador hace en el catálogo (crear, editar o eliminar un plan).
 */
@Component
public class CambioCatalogoConsumer {

    private static final Logger log = LoggerFactory.getLogger(CambioCatalogoConsumer.class);

    private final AuditoriaService auditoriaService;

    public CambioCatalogoConsumer(AuditoriaService auditoriaService) {
        this.auditoriaService = auditoriaService;
    }

    @RabbitListener(
            id = RabbitMQConfig.CATALOGO_CAMBIOS_LISTENER_ID,
            queues = RabbitMQConfig.CATALOGO_CAMBIOS_QUEUE,
            containerFactory = RabbitListenerConfig.MANUAL_ACK_FACTORY
    )
    public void recibirCambio(Message message, Channel channel) throws IOException {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        boolean esReintento = Boolean.TRUE.equals(message.getMessageProperties().getRedelivered());
        String routingKey = message.getMessageProperties().getReceivedRoutingKey();
        String contenido = new String(message.getBody(), StandardCharsets.UTF_8);

        try {
            CambioCatalogoMensaje cambio = CambioCatalogoMensaje.desde(routingKey, contenido);
            AuditoriaCatalogo registro = auditoriaService.registrar(cambio);
            channel.basicAck(deliveryTag, false);
            log.info("[ACK] Cambio '{}' del plan #{} ('{}') registrado en la auditoría #{} | usuario {}",
                    cambio.accion(), cambio.planId(), cambio.nombrePlan(), registro.getId(), cambio.usuario());
        } catch (MensajeInvalidoException e) {
            channel.basicNack(deliveryTag, false, false);
            log.warn("[NACK -> DLQ] Cambio de catálogo inválido: {} | routing key '{}' | mensaje: '{}'",
                    e.getMessage(), routingKey, contenido);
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
