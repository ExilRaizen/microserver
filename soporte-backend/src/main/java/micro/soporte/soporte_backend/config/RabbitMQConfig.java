package micro.soporte.soporte_backend.config;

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
 * Configuración centralizada de RabbitMQ para Soporte.
 *
 * Todos los nombres de exchanges, colas y routing keys están definidos aquí.
 * Deben coincidir con los de Pedidos y Catálogo, que publican en estas mismas colas.
 *
 * Flujo 1 "pedido creado" (exchange direct):
 *   pedidos.exchange --(pedido.creado)--> pedidos.creados.queue
 *   pedidos.dlx --(pedido.fallido)--> pedidos.creados.dlq
 *
 * Flujo 2 "ticket creado" (exchange topic):
 *   microservers.topic --(soporte.ticket.*)--> tickets.queue
 *   microservers.dlx --(tickets.fallido)--> tickets.dlq
 *
 * Flujo 3 "cambios en el catálogo" (exchange topic):
 *   microservers.topic --(catalogo.plan.*)--> catalogo.cambios.queue
 *   microservers.dlx --(catalogo.fallido)--> catalogo.cambios.dlq
 */
@Configuration
public class RabbitMQConfig {

    // ========== Flujo 1: pedido creado (direct) ==========
    public static final String PEDIDOS_EXCHANGE = "pedidos.exchange";
    public static final String PEDIDOS_CREADOS_QUEUE = "pedidos.creados.queue";
    public static final String PEDIDO_CREADO_ROUTING_KEY = "pedido.creado";

    public static final String PEDIDOS_DLX = "pedidos.dlx";
    public static final String PEDIDOS_CREADOS_DLQ = "pedidos.creados.dlq";
    public static final String PEDIDO_FALLIDO_ROUTING_KEY = "pedido.fallido";

    // ========== Exchange topic compartido por los flujos 2 y 3 ==========
    public static final String MICROSERVERS_TOPIC = "microservers.topic";
    public static final String MICROSERVERS_DLX = "microservers.dlx";

    // ========== Flujo 2: ticket creado (topic) ==========
    public static final String TICKETS_QUEUE = "tickets.queue";
    public static final String TICKETS_BINDING_PATTERN = "soporte.ticket.*";
    public static final String TICKET_CREADO_ROUTING_KEY = "soporte.ticket.creado";
    public static final String TICKETS_DLQ = "tickets.dlq";
    public static final String TICKET_FALLIDO_ROUTING_KEY = "tickets.fallido";

    // ========== Flujo 3: cambios en el catálogo (topic) ==========
    public static final String CATALOGO_CAMBIOS_QUEUE = "catalogo.cambios.queue";
    public static final String CATALOGO_BINDING_PATTERN = "catalogo.plan.*";
    public static final String CATALOGO_CAMBIOS_DLQ = "catalogo.cambios.dlq";
    public static final String CATALOGO_FALLIDO_ROUTING_KEY = "catalogo.fallido";

    // ========== Contrato de los mensajes ==========
    // pedido:   pedidoId|clienteEmail|producto|cantidad
    // ticket:   ticketId|clienteEmail|asunto
    // catálogo: planId|nombrePlan|usuario   (la acción va en la routing key)
    public static final String SEPARADOR_MENSAJE = "|";

    // ========== Identificadores de los listeners ==========
    public static final String PEDIDOS_CREADOS_LISTENER_ID = "pedidos-creados-listener";
    public static final String PEDIDOS_DLQ_LISTENER_ID = "pedidos-dlq-listener";
    public static final String TICKETS_LISTENER_ID = "tickets-listener";
    public static final String CATALOGO_CAMBIOS_LISTENER_ID = "catalogo-cambios-listener";
    public static final String MENSAJES_FALLIDOS_LISTENER_ID = "mensajes-fallidos-listener";

    // ===================== Flujo 1 =====================

    @Bean
    public DirectExchange pedidosExchange() {
        return ExchangeBuilder.directExchange(PEDIDOS_EXCHANGE).durable(true).build();
    }

    /**
     * Cola principal. Si un mensaje se rechaza sin reencolar,
     * RabbitMQ lo reenvía al DLX con la routing key "pedido.fallido".
     */
    @Bean
    public Queue pedidosCreadosQueue() {
        return QueueBuilder.durable(PEDIDOS_CREADOS_QUEUE)
                .withArgument("x-dead-letter-exchange", PEDIDOS_DLX)
                .withArgument("x-dead-letter-routing-key", PEDIDO_FALLIDO_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding pedidosCreadosBinding(Queue pedidosCreadosQueue, DirectExchange pedidosExchange) {
        return BindingBuilder.bind(pedidosCreadosQueue)
                .to(pedidosExchange)
                .with(PEDIDO_CREADO_ROUTING_KEY);
    }

    @Bean
    public DirectExchange pedidosDeadLetterExchange() {
        return ExchangeBuilder.directExchange(PEDIDOS_DLX).durable(true).build();
    }

    /**
     * DLQ: guarda los pedidos que no se pudieron procesar, para revisión.
     */
    @Bean
    public Queue pedidosCreadosDlq() {
        return QueueBuilder.durable(PEDIDOS_CREADOS_DLQ).build();
    }

    @Bean
    public Binding pedidosCreadosDlqBinding(Queue pedidosCreadosDlq, DirectExchange pedidosDeadLetterExchange) {
        return BindingBuilder.bind(pedidosCreadosDlq)
                .to(pedidosDeadLetterExchange)
                .with(PEDIDO_FALLIDO_ROUTING_KEY);
    }

    // ============== Exchanges de los flujos 2 y 3 ==============

    /**
     * Exchange topic: enruta por patrón. "soporte.ticket.*" recibe cualquier evento de tickets
     * y "catalogo.plan.*" cualquier cambio de un plan (creado, actualizado o eliminado).
     */
    @Bean
    public TopicExchange microserversTopicExchange() {
        return ExchangeBuilder.topicExchange(MICROSERVERS_TOPIC).durable(true).build();
    }

    /**
     * DLX direct de los flujos 2 y 3: cada cola manda sus rechazos con su propia routing key,
     * así cada una termina en su DLQ.
     */
    @Bean
    public DirectExchange microserversDeadLetterExchange() {
        return ExchangeBuilder.directExchange(MICROSERVERS_DLX).durable(true).build();
    }

    // ===================== Flujo 2 =====================

    @Bean
    public Queue ticketsQueue() {
        return QueueBuilder.durable(TICKETS_QUEUE)
                .withArgument("x-dead-letter-exchange", MICROSERVERS_DLX)
                .withArgument("x-dead-letter-routing-key", TICKET_FALLIDO_ROUTING_KEY)
                .build();
    }

    @Bean
    public Binding ticketsBinding(Queue ticketsQueue, TopicExchange microserversTopicExchange) {
        return BindingBuilder.bind(ticketsQueue)
                .to(microserversTopicExchange)
                .with(TICKETS_BINDING_PATTERN);
    }

    @Bean
    public Queue ticketsDlq() {
        return QueueBuilder.durable(TICKETS_DLQ).build();
    }

    @Bean
    public Binding ticketsDlqBinding(Queue ticketsDlq, DirectExchange microserversDeadLetterExchange) {
        return BindingBuilder.bind(ticketsDlq)
                .to(microserversDeadLetterExchange)
                .with(TICKET_FALLIDO_ROUTING_KEY);
    }

    // ===================== Flujo 3 =====================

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
