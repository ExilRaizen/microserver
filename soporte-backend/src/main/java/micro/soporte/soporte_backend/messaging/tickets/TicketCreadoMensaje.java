package micro.soporte.soporte_backend.messaging.tickets;

import micro.soporte.soporte_backend.config.RabbitMQConfig;
import micro.soporte.soporte_backend.exception.MensajeInvalidoException;

import java.util.regex.Pattern;

/**
 * Evento "ticket creado" que viaja por "tickets.queue".
 * Formato del mensaje: ticketId|clienteEmail|asunto
 */
public record TicketCreadoMensaje(Long ticketId, String clienteEmail, String asunto) {

    private static final int CANTIDAD_CAMPOS = 3;

    public String aTexto() {
        return ticketId + RabbitMQConfig.SEPARADOR_MENSAJE + clienteEmail
                + RabbitMQConfig.SEPARADOR_MENSAJE + asunto.replace(RabbitMQConfig.SEPARADOR_MENSAJE, "/");
    }

    public static TicketCreadoMensaje desdeTexto(String texto) {
        if (texto == null || texto.isBlank()) {
            throw new MensajeInvalidoException("El mensaje está vacío");
        }
        String[] campos = texto.split(Pattern.quote(RabbitMQConfig.SEPARADOR_MENSAJE), -1);
        if (campos.length != CANTIDAD_CAMPOS) {
            throw new MensajeInvalidoException("Formato inválido, se esperaban "
                    + CANTIDAD_CAMPOS + " campos y llegaron " + campos.length);
        }
        try {
            Long ticketId = Long.parseLong(campos[0].trim());
            String clienteEmail = campos[1].trim();
            if (clienteEmail.isEmpty()) {
                throw new MensajeInvalidoException("El ticket no tiene cliente");
            }
            return new TicketCreadoMensaje(ticketId, clienteEmail, campos[2].trim());
        } catch (NumberFormatException e) {
            throw new MensajeInvalidoException("El id del ticket debe ser un número");
        }
    }
}
