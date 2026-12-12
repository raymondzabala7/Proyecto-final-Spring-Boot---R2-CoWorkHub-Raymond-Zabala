package com.coworkhub.business.rules;

import com.coworkhub.business.exception.BusinessException;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.LocalDateTime;

/** Reglas de costo (RN-07) y cancelación (RN-08), sin dependencias de Spring para poder probarlas con un reloj fijo. */
public final class PricingRules {

    private static final BigDecimal HUNDRED = BigDecimal.valueOf(100);

    private PricingRules() {
    }

    /**
     * Costo de la sala: las horas incluidas en el plan no se cobran; las excedentes valen
     * hourlyRate x (1 - overageDiscount/100).
     */
    public static BigDecimal roomCost(BigDecimal hours, BigDecimal remainingIncludedHours,
                                      BigDecimal hourlyRate, BigDecimal overageDiscountPercent) {
        BigDecimal covered = remainingIncludedHours.max(BigDecimal.ZERO).min(hours);
        BigDecimal overage = hours.subtract(covered);
        BigDecimal factor = HUNDRED.subtract(overageDiscountPercent).divide(HUNDRED, 4, RoundingMode.HALF_UP);
        return overage.multiply(hourlyRate).multiply(factor).setScale(2, RoundingMode.HALF_UP);
    }

    /** Cargo por cancelar: 0 con 24 h o más, 50 % del costo de la sala entre 24 h y 2 h, y no se puede con menos de 2 h. */
    public static BigDecimal cancellationFee(LocalDateTime now, LocalDateTime start, BigDecimal roomCost) {
        if (!now.isBefore(start)) {
            throw new BusinessException("RN-08", "La reserva ya empezó y no se puede cancelar");
        }
        Duration anticipation = Duration.between(now, start);
        if (anticipation.compareTo(Duration.ofHours(24)) >= 0) {
            return BigDecimal.ZERO.setScale(2);
        }
        if (anticipation.compareTo(Duration.ofHours(2)) >= 0) {
            return roomCost.multiply(new BigDecimal("0.50")).setScale(2, RoundingMode.HALF_UP);
        }
        throw new BusinessException("RN-08", "No se puede cancelar con menos de 2 horas de anticipación");
    }
}
