package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.AdditionalServiceRequest;
import com.coworkhub.business.dto.AdditionalServiceResponse;
import com.coworkhub.business.service.AdditionalServiceService;
import com.coworkhub.presentation.doc.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/servicios-adicionales")
@Tag(name = "Servicios adicionales", description = "CRUD de Servicios adicionales. Lectura: cualquier usuario autenticado. Escritura: solo ADMIN.")
@ErrorResponses
public class AdditionalServiceController {

    private final AdditionalServiceService service;

    public AdditionalServiceController(AdditionalServiceService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista Servicios adicionales")
    public List<AdditionalServiceResponse> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta un registro de Servicios adicionales")
    public AdditionalServiceResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crea un registro de Servicios adicionales (ADMIN)")
    public AdditionalServiceResponse create(@Valid @RequestBody AdditionalServiceRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualiza un registro de Servicios adicionales (ADMIN)")
    public AdditionalServiceResponse update(@PathVariable Long id, @Valid @RequestBody AdditionalServiceRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Elimina un registro de Servicios adicionales (ADMIN)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
