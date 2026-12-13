package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.presentation.doc.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/disponibilidad")
@Tag(name = "Disponibilidad", description = "Salas libres de una sede en una fecha y rango horario. Cualquier usuario autenticado.")
@ErrorResponses
public class AvailabilityController {

    private final AvailabilityService service;

    public AvailabilityController(AvailabilityService service) {
        this.service = service;
    }

    @GetMapping
    @Operation(summary = "Salas libres de una sede (filtros opcionales: capacidadMinima, equipamientoIds)")
    public List<RoomResponse> free(@RequestParam Long sedeId,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaInicio,
                                   @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime horaFin,
                                   @RequestParam(required = false) Integer capacidadMinima,
                                   @RequestParam(required = false) Set<Long> equipamientoIds) {
        return service.findFreeRooms(sedeId, fecha, horaInicio, horaFin, capacidadMinima, equipamientoIds);
    }
}
