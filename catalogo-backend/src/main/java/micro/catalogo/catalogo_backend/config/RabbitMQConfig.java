package micro.catalogo.catalogo_backend.config;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.DirectExchange;
import org.springframework.amqp.core.ExchangeBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Configuración de RabbitMQ para Catálogo.
 *
 * Catálogo publica en el exchange topic "microservers.topic" cada cambio que un administrador
 * hace en un plan, con la routing key "catalogo.plan.<acción>". Soporte lo consume desde
 * "catalogo.cambios.queue" y lo guarda en la auditoría.
 *
 *   microservers.topic --(catalogo.plan.*)--> catalogo.cambios.queue
 *   microservers.dlx --(catalogo.fallido)--> catalogo.cambios.dlq
 *
 * Los argumentos de la cola son los mismos que declara Soporte; si no coinciden, RabbitMQ rechaza la declaración.
 */
@Configuration
public class RabbitMQConfig {

    public static final String MICROSERVERS_TOPIC = "microservers.topic";
    public static final String MICROSERVERS_DLX = "microservers.dlx";

    public static final String CATALOGO_CAMBIOS_QUEUE = "catalogo.cambios.queue";
    public static final String CATALOGO_BINDING_PATTERN = "catalogo.plan.*";
    public static final String CATALOGO_CAMBIOS_DLQ = "catalogo.cambios.dlq";
    public static final String CATALOGO_FALLIDO_ROUTING_KEY = "catalogo.fallido";

    // Routing keys que publica Catálogo
    public static final String PLAN_CREADO_ROUTING_KEY = "catalogo.plan.creado";
    public static final String PLAN_ACTUALIZADO_ROUTING_KEY = "catalogo.plan.actualizado";
    public static final String PLAN_ELIMINADO_ROUTING_KEY = "catalogo.plan.eliminado";

    // Formato del mensaje: planId|nombrePlan|usuario
    public static final String SEPARADOR_MENSAJE = "|";

    @Bean
    public TopicExchange microserversTopicExchange() {
        return ExchangeBuilder.topicExchange(MICROSERVERS_TOPIC).durable(true).build();
    }

    @Bean
    public DirectExchange microserversDeadLetterExchange() {
        return ExchangeBuilder.directExchange(MICROSERVERS_DLX).durable(true).build();
    }

    @Bean
    public Queue catalogoCambiosQueue() {
        return QueueBuilder.durable(CATALOGO_CAMBIOS_QUEUE)
                .withArgument("x-dead-letter-exchange", MICROSERVERS_DLX)
                .withArgument("x-dead-letter-routing-key", CATALOGO_FALLIDO_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding catalogoCambiosBinding(Queue catalogoCambiosQueue, TopicExchange microserversTopicExchange) {
        return BindingBuilder.bind(catalogoCambiosQueue)
                .to(microserversTopicExchange)
                .with(CATALOGO_BINDING_PATTERN);
    }

    @Bean
    public Queue catalogoCambiosDlq() {
        return QueueBuilder.durable(CATALOGO_CAMBIOS_DLQ).build();
    }

    @Bean
    public Binding catalogoCambiosDlqBinding(Queue catalogoCambiosDlq, DirectExchange microserversDeadLetterExchange) {
        return BindingBuilder.bind(catalogoCambiosDlq)
                .to(microserversDeadLetterExchange)
                .with(CATALOGO_FALLIDO_ROUTING_KEY);
    }
}
