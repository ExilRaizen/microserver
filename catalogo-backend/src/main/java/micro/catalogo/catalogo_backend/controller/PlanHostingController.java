package micro.catalogo.catalogo_backend.controller;

import micro.catalogo.catalogo_backend.messaging.kafka.PlanKafkaPublisher;
import micro.catalogo.catalogo_backend.messaging.rabbit.CambioCatalogoPublisher;
import micro.catalogo.catalogo_backend.model.PlanHosting;
import micro.catalogo.catalogo_backend.repository.PlanHostingRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/catalogo")
public class PlanHostingController {

    private final PlanHostingRepository planHostingRepository;
    private final PlanKafkaPublisher planKafkaPublisher;
    private final CambioCatalogoPublisher cambioCatalogoPublisher;

    public PlanHostingController(PlanHostingRepository planHostingRepository,
                                 PlanKafkaPublisher planKafkaPublisher,
                                 CambioCatalogoPublisher cambioCatalogoPublisher) {
        this.planHostingRepository = planHostingRepository;
        this.planKafkaPublisher = planKafkaPublisher;
        this.cambioCatalogoPublisher = cambioCatalogoPublisher;
    }

    @GetMapping
    public List<PlanHosting> listar() {
        return planHostingRepository.findAll();
    }

    @GetMapping("/{id}")
    public PlanHosting obtener(@PathVariable Long id) {
        return buscar(id);
    }

    /**
     * Cada cambio en un plan se publica en dos lados:
     * - Kafka ("catalogo.planes"): el estado del plan, para que Pedidos tenga su copia del catálogo.
     * - RabbitMQ ("catalogo.plan.*"): la acción del administrador, para la auditoría en Soporte.
     */
    @PreAuthorize("hasAuthority('SCOPE_Catalogo.Manage')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public PlanHosting crear(@RequestBody PlanHostingRequest request, Authentication authentication) {
        validarDatos(request);
        PlanHosting plan = new PlanHosting(
                request.nombre(),
                request.tipoServidor(),
                request.ram(),
                request.slots(),
                request.precio(),
                request.disponible(),
                validarStock(request.stock() != null ? request.stock() : PlanHosting.STOCK_POR_DEFECTO)
        );
        PlanHosting guardado = planHostingRepository.save(plan);
        planKafkaPublisher.publicarPlan(guardado);
        cambioCatalogoPublisher.planCreado(guardado.getId(), guardado.getNombre(), extraerEmail(authentication));
        return guardado;
    }

    @PreAuthorize("hasAuthority('SCOPE_Catalogo.Manage')")
    @PutMapping("/{id}")
    public PlanHosting actualizar(@PathVariable Long id, @RequestBody PlanHostingRequest request,
                                  Authentication authentication) {
        validarDatos(request);
        PlanHosting plan = buscar(id);
        plan.setNombre(request.nombre());
        plan.setTipoServidor(request.tipoServidor());
        plan.setRam(request.ram());
        plan.setSlots(request.slots());
        plan.setPrecio(request.precio());
        plan.setDisponible(request.disponible());
        // Si no se envía stock, se mantiene el actual
        if (request.stock() != null) {
            plan.setStock(validarStock(request.stock()));
        }
        PlanHosting guardado = planHostingRepository.save(plan);
        planKafkaPublisher.publicarPlan(guardado);
        cambioCatalogoPublisher.planActualizado(guardado.getId(), guardado.getNombre(), extraerEmail(authentication));
        return guardado;
    }

    @PreAuthorize("hasAuthority('SCOPE_Catalogo.Manage')")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void eliminar(@PathVariable Long id, Authentication authentication) {
        PlanHosting plan = buscar(id);
        planHostingRepository.delete(plan);
        // Tombstone: evento sin valor que le indica a Kafka y a Pedidos que el plan ya no existe
        planKafkaPublisher.publicarEliminacion(id);
        cambioCatalogoPublisher.planEliminado(id, plan.getNombre(), extraerEmail(authentication));
    }

    private PlanHosting buscar(Long id) {
        return planHostingRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plan no encontrado"));
    }

    private void validarDatos(PlanHostingRequest request) {
        if (request.nombre() == null || request.nombre().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El nombre del plan es obligatorio");
        }
    }

    private int validarStock(int stock) {
        if (stock < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El stock no puede ser negativo");
        }
        return stock;
    }

    private String extraerEmail(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            String email = jwt.getClaimAsString("preferred_username");
            if (email == null) {
                email = jwt.getClaimAsString("upn");
            }
            return email != null ? email : "desconocido";
        }
        return "desconocido";
    }
}
