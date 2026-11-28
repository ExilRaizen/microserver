package micro.soporte.soporte_backend.repository;

import micro.soporte.soporte_backend.model.AuditoriaCatalogo;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AuditoriaCatalogoRepository extends JpaRepository<AuditoriaCatalogo, Long> {

    List<AuditoriaCatalogo> findTop50ByOrderByFechaDesc();
}
