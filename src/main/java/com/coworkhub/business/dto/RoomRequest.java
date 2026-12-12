package com.coworkhub.business.dto;

import com.coworkhub.persistence.entity.RoomType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.util.Set;

public record RoomRequest(
        @NotBlank String name,
        @NotNull RoomType type,
        @NotNull @Min(1) Integer capacity,
        @NotNull @DecimalMin("0.0") BigDecimal hourlyRate,
        Boolean active,
        @NotNull Long locationId,
        Set<Long> equipmentIds) {
}
