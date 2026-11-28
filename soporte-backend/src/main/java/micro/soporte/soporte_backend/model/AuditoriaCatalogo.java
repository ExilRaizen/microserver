package micro.soporte.soporte_backend.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;

import java.time.LocalDateTime;

/**
 * Registro de un cambio hecho en el catálogo, recibido por RabbitMQ desde Catálogo.
 */
@Entity
public class AuditoriaCatalogo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String accion;

    @Column(nullable = false)
    private Long planId;

    private String nombrePlan;

    @Column(nullable = false)
    private String usuario;

    @Column(nullable = false)
    private LocalDateTime fecha;

    public AuditoriaCatalogo() {
    }

    public AuditoriaCatalogo(String accion, Long planId, String nombrePlan, String usuario, LocalDateTime fecha) {
        this.accion = accion;
        this.planId = planId;
        this.nombrePlan = nombrePlan;
        this.usuario = usuario;
        this.fecha = fecha;
    }

    public Long getId() {
        return id;
    }

    public String getAccion() {
        return accion;
    }

    public Long getPlanId() {
        return planId;
    }

    public String getNombrePlan() {
        return nombrePlan;
    }

    public String getUsuario() {
        return usuario;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
