package com.coworkhub.business.dto;

import jakarta.validation.constraints.NotBlank;

public record EquipmentRequest(@NotBlank String name) {
}
