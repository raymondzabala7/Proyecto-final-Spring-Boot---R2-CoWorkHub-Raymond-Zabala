package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.RoomRequest;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.service.RoomService;
import com.coworkhub.presentation.doc.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/salas")
@Tag(name = "Salas", description = "CRUD de salas con su equipamiento. Lectura: autenticado. Escritura: solo ADMIN.")
@ErrorResponses
public class RoomController {

    private final RoomService service;

    public RoomController(RoomService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Lista salas (filtro opcional ?sedeId=)")
    public List<RoomResponse> list(@RequestParam(required = false) Long sedeId) {
        return service.findAll(sedeId);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulta una sala")
    public RoomResponse get(@PathVariable Long id) {
        return service.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Crea una sala (ADMIN)")
    public RoomResponse create(@Valid @RequestBody RoomRequest request) {
        return service.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Actualiza una sala (ADMIN)")
    public RoomResponse update(@PathVariable Long id, @Valid @RequestBody RoomRequest request) {
        return service.update(id, request);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @Operation(summary = "Elimina una sala (ADMIN)")
    public void delete(@PathVariable Long id) {
        service.delete(id);
    }
}
