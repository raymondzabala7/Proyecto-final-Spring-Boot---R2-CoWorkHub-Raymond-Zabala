package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.LocationRequest;
import com.coworkhub.business.dto.LocationResponse;
import com.coworkhub.business.service.LocationService;
import com.coworkhub.presentation.doc.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/sedes")
@Tag(name = "Sedes", description = "CRUD de Sedes. Lectura: cualquier usuario autenticado. Escritura: solo ADMIN.")
@ErrorResponses
public class LocationController {

    private final LocationService service;

    public LocationController(LocationService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista Sedes")
    public List<LocationResponse> list() {
        return service.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta un registro de Sedes")
    public LocationResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crea un registro de Sedes (ADMIN)")
    public LocationResponse create(@Valid @RequestBody LocationRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualiza un registro de Sedes (ADMIN)")
    public LocationResponse update(@PathVariable Long id, @Valid @RequestBody LocationRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Elimina un registro de Sedes (ADMIN)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
