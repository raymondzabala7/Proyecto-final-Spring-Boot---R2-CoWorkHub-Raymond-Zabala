package com.coworkhub.business.service;

import com.coworkhub.business.dto.ConsumptionResponse;

import java.math.BigDecimal;
import java.time.YearMonth;

public interface ConsumptionService {
    /** Horas que el miembro ya consume en el mes (reservas PENDING, CONFIRMED y COMPLETED). */
    BigDecimal usedHours(Long memberId, YearMonth month);
    ConsumptionResponse consumption(Long memberId, YearMonth month);
}
