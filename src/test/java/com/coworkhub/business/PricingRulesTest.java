package com.coworkhub.business;

import com.coworkhub.business.exception.BusinessException;
import com.coworkhub.business.rules.PricingRules;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneOffset;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Pruebas con un Clock fijo de las reglas RN-07 (costo) y RN-08 (cancelación). */
class PricingRulesTest {

    private final Clock clock = Clock.fixed(Instant.parse("2030-06-03T10:00:00Z"), ZoneOffset.UTC);
    private final LocalDateTime now = LocalDateTime.now(clock);

    private static BigDecimal bd(String v) {
        return new BigDecimal(v);
    }

    @Test
    void cancelWith30HoursHasNoFee() {            // escenario 5
        assertEquals(bd("0.00"), PricingRules.cancellationFee(now, now.plusHours(30), bd("60000.00")));
    }

    @Test
    void cancelWithExactly24HoursHasNoFee() {
        assertEquals(bd("0.00"), PricingRules.cancellationFee(now, now.plusHours(24), bd("60000.00")));
    }

    @Test
    void cancelWith5HoursChargesHalfTheRoomCost() { // escenario 6
        assertEquals(bd("30000.00"), PricingRules.cancellationFee(now, now.plusHours(5), bd("60000.00")));
    }

    @Test
    void cancelWithExactly2HoursChargesHalf() {
        assertEquals(bd("20000.00"), PricingRules.cancellationFee(now, now.plusHours(2), bd("40000.00")));
    }

    @Test
    void cancelWith1HourIsRejected() {            // escenario 7
        BusinessException ex = assertThrows(BusinessException.class,
                () -> PricingRules.cancellationFee(now, now.plusHours(1), bd("60000.00")));
        assertEquals("RN-08", ex.getCode());
    }

    @Test
    void cancelAfterStartIsRejected() {
        assertThrows(BusinessException.class,
                () -> PricingRules.cancellationFee(now, now.minusMinutes(10), bd("60000.00")));
    }

    @Test
    void includedHoursAreNotCharged() {
        assertEquals(bd("0.00"), PricingRules.roomCost(bd("2"), bd("5"), bd("60000"), bd("20")));
    }

    @Test
    void overageHoursGetTheDiscount() {
        // 1 h cubierta por el plan y 1 h excedente: 60000 x (1 - 0.20) = 48000
        assertEquals(bd("48000.00"), PricingRules.roomCost(bd("2"), bd("1"), bd("60000"), bd("20")));
    }

    @Test
    void noRemainingHoursChargesEverythingWithDiscount() {
        assertEquals(bd("90000.00"), PricingRules.roomCost(bd("2"), bd("0"), bd("50000"), bd("10")));
    }
}
