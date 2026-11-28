package micro.soporte.soporte_backend.service;

import micro.soporte.soporte_backend.exception.MensajeInvalidoException;
import micro.soporte.soporte_backend.model.Ticket;
import micro.soporte.soporte_backend.repository.TicketRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Locale;

/**
 * Crea y clasifica tickets de soporte.
 *
 * Además de los tickets de los usuarios, crea tickets de sistema cuando un mensaje
 * termina en una DLQ de RabbitMQ o en el DLT de Kafka, para que el equipo de soporte lo revise.
 */
@Service
public class TicketService {

    private static final String ASUNTO_PEDIDO_FALLIDO = "Pedido no procesado";
    private static final String ASUNTO_EVENTO_KAFKA_FALLIDO = "Evento de Kafka no procesado";
    private static final String ASUNTO_MENSAJE_FALLIDO = "Mensaje de RabbitMQ no procesado";
    private static final String EMAIL_SISTEMA = "sistema@microservers";
    private static final String ESTADO_INICIAL = "ABIERTO";

    public static final String PRIORIDAD_ALTA = "ALTA";
    public static final String PRIORIDAD_MEDIA = "MEDIA";
    public static final String PRIORIDAD_BAJA = "BAJA";

    private static final List<String> PALABRAS_ALTA = List.of("caido", "caído", "urgente", "no funciona", "no responde", "error");
    private static final List<String> PALABRAS_MEDIA = List.of("lento", "pago", "factura", "cobro", "renovar");

    private final TicketRepository ticketRepository;

    public TicketService(TicketRepository ticketRepository) {
        this.ticketRepository = ticketRepository;
    }

    public Ticket crearTicketDeUsuario(String clienteEmail, String asunto, String mensaje) {
        return ticketRepository.save(new Ticket(clienteEmail, asunto, mensaje, ESTADO_INICIAL, LocalDateTime.now()));
    }

    public Ticket crearTicketPorPedidoFallido(String clienteEmail, String detalle) {
        Ticket ticket = new Ticket(clienteEmail, ASUNTO_PEDIDO_FALLIDO, detalle, ESTADO_INICIAL, LocalDateTime.now());
        ticket.setPrioridad(PRIORIDAD_ALTA);
        return ticketRepository.save(ticket);
    }

    /**
     * Ticket para un evento que terminó en "pedidos.eventos.DLT".
     * El evento puede venir roto, así que no siempre se sabe el cliente: se usa una cuenta del sistema.
     */
    public Ticket crearTicketPorEventoKafkaFallido(String detalle) {
        Ticket ticket = new Ticket(EMAIL_SISTEMA, ASUNTO_EVENTO_KAFKA_FALLIDO, detalle, ESTADO_INICIAL, LocalDateTime.now());
        ticket.setPrioridad(PRIORIDAD_ALTA);
        return ticketRepository.save(ticket);
    }

    /**
     * Ticket para un mensaje que terminó en "tickets.dlq" o "catalogo.cambios.dlq".
     */
    public Ticket crearTicketPorMensajeFallido(String cola, String contenido) {
        String detalle = "Mensaje no procesado en la cola " + cola + ": " + contenido;
        if (detalle.length() > 2000) {
            detalle = detalle.substring(0, 1997) + "...";
        }
        Ticket ticket = new Ticket(EMAIL_SISTEMA, ASUNTO_MENSAJE_FALLIDO, detalle, ESTADO_INICIAL, LocalDateTime.now());
        ticket.setPrioridad(PRIORIDAD_ALTA);
        return ticketRepository.save(ticket);
    }

    /**
     * Se llama desde el consumidor de "tickets.queue". Si el ticket no existe,
     * el mensaje no sirve y se manda a la DLQ.
     */
    public Ticket asignarPrioridad(Long ticketId) {
        Ticket ticket = ticketRepository.findById(ticketId)
                .orElseThrow(() -> new MensajeInvalidoException("El ticket #" + ticketId + " no existe"));
        ticket.setPrioridad(calcularPrioridad(ticket.getAsunto(), ticket.getMensaje()));
        return ticketRepository.save(ticket);
    }

    /**
     * Regla simple por palabras clave en el asunto y el mensaje.
     */
    public static String calcularPrioridad(String asunto, String mensaje) {
        String texto = ((asunto == null ? "" : asunto) + " " + (mensaje == null ? "" : mensaje)).toLowerCase(Locale.ROOT);
        if (PALABRAS_ALTA.stream().anyMatch(texto::contains)) {
            return PRIORIDAD_ALTA;
        }
        if (PALABRAS_MEDIA.stream().anyMatch(texto::contains)) {
            return PRIORIDAD_MEDIA;
        }
        return PRIORIDAD_BAJA;
    }
}
