package micro.soporte.soporte_backend.exception;

/**
 * Un mensaje de RabbitMQ que no cumple el formato esperado.
 * Reintentarlo no sirve, así que el consumidor lo manda directo a su DLQ.
 */
public class MensajeInvalidoException extends RuntimeException {

    public MensajeInvalidoException(String mensaje) {
        super(mensaje);
    }
}
