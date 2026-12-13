package com.coworkhub.presentation.controller;

import com.coworkhub.business.dto.LoginRequest;
import com.coworkhub.business.dto.LoginResponse;
import com.coworkhub.business.dto.ProfileResponse;
import com.coworkhub.business.service.AuthService;
import com.coworkhub.presentation.doc.ErrorResponses;
import com.coworkhub.security.SecurityUtils;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirements;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/auth")
@Tag(name = "Autenticación", description = "Inicio de sesión y perfil del usuario autenticado")
@ErrorResponses
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    @SecurityRequirements
    @Operation(summary = "Inicia sesión y devuelve un JWT que vence en 60 min (público)")
    public LoginResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/perfil")
    @Operation(summary = "Usuario, rol y miembroId del token")
    public ProfileResponse profile(Authentication auth) {
        Jwt jwt = (Jwt) auth.getPrincipal();
        return new ProfileResponse(jwt.getSubject(), jwt.getClaimAsString("role"), SecurityUtils.currentMemberId(auth));
    }
}
