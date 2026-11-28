package micro.soporte.soporte_backend.controller;

import micro.soporte.soporte_backend.messaging.tickets.TicketEventPublisher;
import micro.soporte.soporte_backend.model.AuditoriaCatalogo;
import micro.soporte.soporte_backend.model.Notificacion;
import micro.soporte.soporte_backend.model.Ticket;
import micro.soporte.soporte_backend.repository.NotificacionRepository;
import micro.soporte.soporte_backend.repository.TicketRepository;
import micro.soporte.soporte_backend.service.AuditoriaService;
import micro.soporte.soporte_backend.service.TicketService;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/soporte")
public class TicketController {

    private final TicketRepository ticketRepository;
    private final TicketService ticketService;
    private final TicketEventPublisher ticketEventPublisher;
    private final NotificacionRepository notificacionRepository;
    private final AuditoriaService auditoriaService;

    public TicketController(TicketRepository ticketRepository,
                            TicketService ticketService,
                            TicketEventPublisher ticketEventPublisher,
                            NotificacionRepository notificacionRepository,
                            AuditoriaService auditoriaService) {
        this.ticketRepository = ticketRepository;
        this.ticketService = ticketService;
        this.ticketEventPublisher = ticketEventPublisher;
        this.notificacionRepository = notificacionRepository;
        this.auditoriaService = auditoriaService;
    }

    /**
     * Guarda el ticket y lo publica en RabbitMQ (exchange topic).
     * La prioridad la asigna después el consumidor de "tickets.queue".
     */
    @PreAuthorize("hasAuthority('SCOPE_Soporte.Create')")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Ticket crear(@RequestBody TicketRequest request, Authentication authentication) {
        if (request.asunto() == null || request.asunto().isBlank()
                || request.mensaje() == null || request.mensaje().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "El asunto y el mensaje son obligatorios");
        }
        Ticket ticket = ticketService.crearTicketDeUsuario(extraerEmail(authentication),
                request.asunto().trim(), request.mensaje().trim());
        ticketEventPublisher.publicarTicketCreado(ticket);
        return ticket;
    }

    @GetMapping
    public List<Ticket> listar() {
        return ticketRepository.findAll(Sort.by(Sort.Direction.DESC, "fechaCreacion"));
    }

    @GetMapping("/{id}")
    public Ticket obtener(@PathVariable Long id) {
        return ticketRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Ticket no encontrado"));
    }

    /**
     * Notificaciones del usuario conectado (las genera el consumidor de pedidos de RabbitMQ).
     */
    @GetMapping("/notificaciones")
    public List<Notificacion> misNotificaciones(Authentication authentication) {
        return notificacionRepository.findByClienteEmailOrderByFechaCreacionDesc(extraerEmail(authentication));
    }

    /**
     * Últimos cambios del catálogo, recibidos por la cola "catalogo.cambios.queue".
     */
    @GetMapping("/auditoria")
    public List<AuditoriaCatalogo> auditoria() {
        return auditoriaService.ultimos();
    }

    private String extraerEmail(Authentication authentication) {
        if (authentication instanceof JwtAuthenticationToken jwtAuth) {
            Jwt jwt = jwtAuth.getToken();
            String email = jwt.getClaimAsString("preferred_username");
            if (email == null) {
                email = jwt.getClaimAsString("upn");
            }
            if (email == null) {
                email = jwt.getClaimAsString("email");
            }
            return email != null ? email : "desconocido";
        }
        return "desconocido";
    }
}
