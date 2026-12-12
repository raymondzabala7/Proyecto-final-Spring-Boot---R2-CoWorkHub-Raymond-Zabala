package com.coworkhub.business.dto;

import java.math.BigDecimal;

public record PlanResponse(Long id, String name, Integer includedHoursPerMonth,
                           BigDecimal overageDiscount, Integer maxActiveBookings) {
}
