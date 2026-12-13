package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.BookingRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceRequest;
import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.security.SecurityUtils;
import com.coworkhub.presentation.doc.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/reservas")
@Tag(name = "Reservas", description = "Reservas de salas. ADMIN y RECEPTIONIST gestionan todas; MEMBER solo las suyas.")
@ErrorResponses
public class BookingController {

    private static final String STAFF_OR_OWNER = "hasAnyRole('ADMIN','RECEPTIONIST') or @access.ownsBooking(authentication, #id)";

    private final BookingService service;

    public BookingController(BookingService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @Operation(summary = "Crea una reserva con sus servicios y devuelve el costo calculado",
            description = "Para MEMBER la reserva es siempre a su nombre. ADMIN/RECEPTIONIST deben enviar memberId.")
    public BookingResponse create(@Valid @RequestBody BookingRequest request, Authentication auth) {
        Long memberId;
        if (SecurityUtils.isMember(auth)) {
            memberId = SecurityUtils.currentMemberId(auth);
            if (memberId == null || (request.memberId() != null && !request.memberId().equals(memberId))) {
                throw new AccessDeniedException("Un miembro solo puede reservar a su nombre");
            }
        } else {
            if (request.memberId() == null) {
                throw new BadRequestException("memberId es obligatorio para ADMIN y RECEPTIONIST");
            }
            memberId = request.memberId();
        }
        return service.create(request, memberId);
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @Operation(summary = "Lista reservas por miembro, por sala y fecha, o por estado",
            description = "Filtros: ?miembroId= | ?salaId=&fecha=yyyy-MM-dd | ?estado=. Un MEMBER siempre ve solo las suyas.")
    public List<BookingResponse> list(@RequestParam(required = false) Long miembroId,
                                      @RequestParam(required = false) Long salaId,
                                      @RequestParam(required = false)
                                      @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                      @RequestParam(required = false) BookingStatus estado,
                                      Authentication auth) {
        if (SecurityUtils.isMember(auth)) {
            Long own = SecurityUtils.currentMemberId(auth);
            if (own == null || (miembroId != null && !miembroId.equals(own))) {
                throw new AccessDeniedException("Un miembro solo puede ver sus reservas");
            }
            miembroId = own;
        }
        return service.search(miembroId, salaId, fecha, estado);
    }

    @GetMapping("/{id}")
    @PreAuthorize(STAFF_OR_OWNER)
    @Operation(summary = "Consulta una reserva (MEMBER solo la suya)")
    public BookingResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping("/{id}/servicios")
    @PreAuthorize(STAFF_OR_OWNER)
    @Operation(summary = "Agrega un servicio a una reserva PENDING y recalcula el costo")
    public BookingResponse addService(@PathVariable Long id, @Valid @RequestBody BookingServiceRequest request) {
        return service.addService(id, request);
    }

    @DeleteMapping("/{id}/servicios/{servicioId}")
    @PreAuthorize(STAFF_OR_OWNER)
    @Operation(summary = "Quita un servicio de una reserva PENDING y recalcula el costo")
    public BookingResponse removeService(@PathVariable Long id, @PathVariable Long servicioId) {
        return service.removeService(id, servicioId);
    }

    @PatchMapping("/{id}/confirmar")
    @PreAuthorize(STAFF_OR_OWNER)
    @Operation(summary = "Confirma una reserva (PENDING -> CONFIRMED)")
    public BookingResponse confirm(@PathVariable Long id) {
        return service.confirm(id);
    }

    @PatchMapping("/{id}/cancelar")
    @PreAuthorize(STAFF_OR_OWNER)
    @Operation(summary = "Cancela una reserva aplicando RN-08 y devuelve el cargo (cancellationFee)")
    public BookingResponse cancel(@PathVariable Long id) {
        return service.cancel(id);
    }

    @PatchMapping("/{id}/completar")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Marca una reserva como completada (CONFIRMED -> COMPLETED)")
    public BookingResponse complete(@PathVariable Long id) {
        return service.complete(id);
    }
}
