package com.coworkhub.business.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDateTime;
import java.util.List;

/** memberId es obligatorio para ADMIN/RECEPTIONIST; para MEMBER se toma del token. */
public record BookingRequest(
        @NotNull Long roomId,
        Long memberId,
        @NotNull LocalDateTime startTime,
        @NotNull LocalDateTime endTime,
        @NotNull @Min(1) Integer attendees,
        List<@Valid BookingServiceRequest> services) {
}
