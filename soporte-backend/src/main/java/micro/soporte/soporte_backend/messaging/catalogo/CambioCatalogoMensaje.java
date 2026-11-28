package micro.soporte.soporte_backend.messaging.catalogo;

import micro.soporte.soporte_backend.config.RabbitMQConfig;
import micro.soporte.soporte_backend.exception.MensajeInvalidoException;

import java.util.Set;
import java.util.regex.Pattern;

/**
 * Evento de cambio en el catálogo que publica Catálogo.
 * La acción viene en la routing key (catalogo.plan.creado / actualizado / eliminado)
 * y el cuerpo tiene el formato: planId|nombrePlan|usuario
 */
public record CambioCatalogoMensaje(String accion, Long planId, String nombrePlan, String usuario) {

    private static final String PREFIJO_ROUTING_KEY = "catalogo.plan.";
    private static final Set<String> ACCIONES_VALIDAS = Set.of("creado", "actualizado", "eliminado");
    private static final int CANTIDAD_CAMPOS = 3;

    public static CambioCatalogoMensaje desde(String routingKey, String texto) {
        if (routingKey == null || !routingKey.startsWith(PREFIJO_ROUTING_KEY)) {
            throw new MensajeInvalidoException("Routing key inesperada: " + routingKey);
        }
        String accion = routingKey.substring(PREFIJO_ROUTING_KEY.length());
        if (!ACCIONES_VALIDAS.contains(accion)) {
            throw new MensajeInvalidoException("Acción desconocida: " + accion);
        }
        if (texto == null || texto.isBlank()) {
            throw new MensajeInvalidoException("El mensaje está vacío");
        }
        String[] campos = texto.split(Pattern.quote(RabbitMQConfig.SEPARADOR_MENSAJE), -1);
        if (campos.length != CANTIDAD_CAMPOS) {
            throw new MensajeInvalidoException("Formato inválido, se esperaban "
                    + CANTIDAD_CAMPOS + " campos y llegaron " + campos.length);
        }
        try {
            return new CambioCatalogoMensaje(accion, Long.parseLong(campos[0].trim()),
                    campos[1].trim(), campos[2].trim());
        } catch (NumberFormatException e) {
            throw new MensajeInvalidoException("El id del plan debe ser un número");
        }
    }
}
