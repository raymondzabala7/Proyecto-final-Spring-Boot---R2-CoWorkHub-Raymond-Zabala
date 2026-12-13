package com.coworkhub.presentation.doc;

import com.coworkhub.business.dto.ErrorResponse;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.ExampleObject;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Documenta en Swagger las respuestas de error comunes con el cuerpo de error único. */
@Target({ElementType.TYPE, ElementType.METHOD})
@Retention(RetentionPolicy.RUNTIME)
@ApiResponses({
        @ApiResponse(responseCode = "400", description = "Datos faltantes o con formato inválido",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(value = "{\"error\":\"name: no debe estar vacío\",\"codigo\":\"VALIDATION\",\"timestamp\":\"2030-06-03T13:00:00Z\"}"))),
        @ApiResponse(responseCode = "401", description = "Sin token, o token alterado o vencido",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(value = "{\"error\":\"Token ausente, alterado o vencido\",\"codigo\":\"UNAUTHORIZED\",\"timestamp\":\"2030-06-03T13:00:00Z\"}"))),
        @ApiResponse(responseCode = "403", description = "El usuario no tiene permiso",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(value = "{\"error\":\"No tienes permiso para realizar esta operación\",\"codigo\":\"FORBIDDEN\",\"timestamp\":\"2030-06-03T13:00:00Z\"}"))),
        @ApiResponse(responseCode = "404", description = "El recurso no existe",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(value = "{\"error\":\"Sala no encontrada: 99\",\"codigo\":\"NOT_FOUND\",\"timestamp\":\"2030-06-03T13:00:00Z\"}"))),
        @ApiResponse(responseCode = "409", description = "Se viola una regla de negocio o hay un duplicado",
                content = @Content(schema = @Schema(implementation = ErrorResponse.class),
                        examples = @ExampleObject(value = "{\"error\":\"La sala ya está reservada en ese horario\",\"codigo\":\"RN-01\",\"timestamp\":\"2030-06-03T13:00:00Z\"}")))
})
public @interface ErrorResponses {
}
