package micro.soporte.soporte_backend.service;

import micro.soporte.soporte_backend.messaging.catalogo.CambioCatalogoMensaje;
import micro.soporte.soporte_backend.model.AuditoriaCatalogo;
import micro.soporte.soporte_backend.repository.AuditoriaCatalogoRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Guarda y consulta los cambios del catálogo que llegan por RabbitMQ.
 */
@Service
public class AuditoriaService {

    private final AuditoriaCatalogoRepository auditoriaRepository;

    public AuditoriaService(AuditoriaCatalogoRepository auditoriaRepository) {
        this.auditoriaRepository = auditoriaRepository;
    }

    public AuditoriaCatalogo registrar(CambioCatalogoMensaje cambio) {
        return auditoriaRepository.save(new AuditoriaCatalogo(
                cambio.accion(), cambio.planId(), cambio.nombrePlan(), cambio.usuario(), LocalDateTime.now()));
    }

    public List<AuditoriaCatalogo> ultimos() {
        return auditoriaRepository.findTop50ByOrderByFechaDesc();
    }
}
