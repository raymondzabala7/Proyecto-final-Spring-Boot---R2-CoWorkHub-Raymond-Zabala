package com.coworkhub.business.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MemberRequest(
        @NotBlank String documentNumber,
        @NotBlank String fullName,
        @NotBlank @Email String email,
        @NotNull Long planId,
        @NotBlank String username,
        @NotBlank @Size(min = 6) String password) {
}
