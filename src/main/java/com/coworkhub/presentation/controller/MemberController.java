package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.*;
import com.coworkhub.business.service.ConsumptionService;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.entity.MemberStatus;
import com.coworkhub.presentation.doc.ErrorResponses;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import org.springframework.format.annotation.DateTimeFormat;

import java.time.YearMonth;
import java.util.List;

@RestController
@RequestMapping("/api/miembros")
@Tag(name = "Miembros", description = "Gestión de miembros. ADMIN y RECEPTIONIST gestionan; MEMBER solo consulta lo suyo.")
@ErrorResponses
public class MemberController {

    private final MemberService memberService;
    private final ConsumptionService consumptionService;

    public MemberController(MemberService memberService, ConsumptionService consumptionService) {
        this.memberService = memberService;
        this.consumptionService = consumptionService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Lista miembros con filtros opcionales ?nombre= y ?estado=")
    public List<MemberResponse> list(@RequestParam(required = false) String nombre,
                                     @RequestParam(required = false) MemberStatus estado) {
        return memberService.findAll(nombre, estado);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST') or @access.isOwnMember(authentication, #id)")
    @Operation(summary = "Consulta un miembro (MEMBER solo el suyo)")
    public MemberResponse get(@PathVariable Long id) {
        return memberService.findById(id);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Registra un miembro junto con su usuario (rol MEMBER)")
    public MemberResponse create(@Valid @RequestBody MemberRequest request) {
        return memberService.create(request);
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Actualiza nombre, email y plan")
    public MemberResponse update(@PathVariable Long id, @Valid @RequestBody MemberUpdateRequest request) {
        return memberService.update(id, request);
    }

    @PatchMapping("/{id}/suspender")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Suspende un miembro")
    public MemberResponse suspend(@PathVariable Long id) {
        return memberService.suspend(id);
    }

    @PatchMapping("/{id}/activar")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Reactiva un miembro")
    public MemberResponse activate(@PathVariable Long id) {
        return memberService.activate(id);
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @Operation(summary = "Elimina un miembro (RN-12: no si tiene reservas)")
    public void delete(@PathVariable Long id) {
        memberService.delete(id);
    }

    @GetMapping("/{id}/consumo")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST') or @access.isOwnMember(authentication, #id)")
    @Operation(summary = "Consumo mensual: horas incluidas, usadas, restantes y excedentes (?mes=yyyy-MM)")
    public ConsumptionResponse consumption(@PathVariable Long id,
                                           @RequestParam(required = false)
                                           @DateTimeFormat(pattern = "yyyy-MM") YearMonth mes) {
        return consumptionService.consumption(id, mes == null ? YearMonth.now() : mes);
    }
}
