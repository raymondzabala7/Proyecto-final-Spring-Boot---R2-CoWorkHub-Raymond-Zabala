package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.PlanRequest;
import com.coworkhub.business.dto.PlanResponse;
import com.coworkhub.business.service.PlanService;
import com.coworkhub.presentation.doc.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/planes")
@Tag(name = "Planes", description = "CRUD de Planes. Lectura: cualquier usuario autenticado. Escritura: solo ADMIN.")
@ErrorResponses
public class PlanController {

    private final PlanService service;

    public PlanController(PlanService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista Planes")
    public List<PlanResponse> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta un registro de Planes")
    public PlanResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crea un registro de Planes (ADMIN)")
    public PlanResponse create(@Valid @RequestBody PlanRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualiza un registro de Planes (ADMIN)")
    public PlanResponse update(@PathVariable Long id, @Valid @RequestBody PlanRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Elimina un registro de Planes (ADMIN)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
