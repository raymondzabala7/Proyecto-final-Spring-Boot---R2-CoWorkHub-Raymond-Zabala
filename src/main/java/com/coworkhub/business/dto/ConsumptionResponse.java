package com.coworkhub.business.dto;

import java.math.BigDecimal;

public record ConsumptionResponse(Long memberId, String month, Integer includedHours, BigDecimal usedHours,
                                  BigDecimal remainingHours, BigDecimal overageHours) {
}
