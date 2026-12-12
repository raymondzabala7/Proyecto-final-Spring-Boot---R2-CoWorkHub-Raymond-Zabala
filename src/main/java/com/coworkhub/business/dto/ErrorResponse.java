package com.coworkhub.business.dto;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Cuerpo único de error de la API")
public record ErrorResponse(
        @Schema(example = "La sala ya está reservada en ese horario") String error,
        @Schema(example = "RN-01") String codigo,
        @Schema(example = "2030-06-03T13:00:00Z") String timestamp) {
}
