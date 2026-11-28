package micro.catalogo.catalogo_backend.messaging.rabbit;

import micro.catalogo.catalogo_backend.config.RabbitMQConfig;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.AmqpTemplate;
import org.springframework.stereotype.Component;

/**
 * Publica en RabbitMQ las acciones que hace un administrador sobre el catálogo.
 * La acción va en la routing key (catalogo.plan.creado / actualizado / eliminado)
 * y el cuerpo lleva planId|nombrePlan|usuario.
 */
@Component
public class CambioCatalogoPublisher {

    private static final Logger log = LoggerFactory.getLogger(CambioCatalogoPublisher.class);

    private final AmqpTemplate amqpTemplate;

    public CambioCatalogoPublisher(AmqpTemplate amqpTemplate) {
        this.amqpTemplate = amqpTemplate;
    }

    public void planCreado(Long planId, String nombre, String usuario) {
        publicar(RabbitMQConfig.PLAN_CREADO_ROUTING_KEY, planId, nombre, usuario);
    }

    public void planActualizado(Long planId, String nombre, String usuario) {
        publicar(RabbitMQConfig.PLAN_ACTUALIZADO_ROUTING_KEY, planId, nombre, usuario);
    }

    public void planEliminado(Long planId, String nombre, String usuario) {
        publicar(RabbitMQConfig.PLAN_ELIMINADO_ROUTING_KEY, planId, nombre, usuario);
    }

    /**
     * Si RabbitMQ falla, el cambio ya quedó en la base de datos: solo se registra el error.
     */
    private void publicar(String routingKey, Long planId, String nombre, String usuario) {
        String sep = RabbitMQConfig.SEPARADOR_MENSAJE;
        String mensaje = planId + sep + limpiar(nombre) + sep + limpiar(usuario);
        try {
            amqpTemplate.convertAndSend(RabbitMQConfig.MICROSERVERS_TOPIC, routingKey, mensaje);
            log.info("[RABBITMQ] Cambio del plan #{} publicado en {} con routing key '{}'",
                    planId, RabbitMQConfig.MICROSERVERS_TOPIC, routingKey);
        } catch (RuntimeException e) {
            log.error("[RABBITMQ] No se pudo publicar el cambio del plan #{}: {}", planId, e.getMessage());
        }
    }

    private String limpiar(String texto) {
        return texto == null ? "" : texto.replace(RabbitMQConfig.SEPARADOR_MENSAJE, "/");
    }
}
