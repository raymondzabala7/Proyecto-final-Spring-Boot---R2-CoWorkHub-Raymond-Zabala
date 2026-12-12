package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.ConsumptionResponse;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.service.ConsumptionService;
import com.coworkhub.persistence.entity.Booking;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Duration;
import java.time.YearMonth;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ConsumptionServiceImpl implements ConsumptionService {

    private static final List<BookingStatus> CONSUMING =
            List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED, BookingStatus.COMPLETED);

    private final BookingRepository bookingRepository;
    private final MemberRepository memberRepository;

    @Override
    @Transactional(readOnly = true)
    public BigDecimal usedHours(Long memberId, YearMonth month) {
        List<Booking> bookings = bookingRepository
                .findByMemberIdAndStatusInAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                        memberId, CONSUMING, month.atDay(1).atStartOfDay(), month.plusMonths(1).atDay(1).atStartOfDay());
        long minutes = bookings.stream()
                .mapToLong(b -> Duration.between(b.getStartTime(), b.getEndTime()).toMinutes()).sum();
        return BigDecimal.valueOf(minutes).divide(BigDecimal.valueOf(60), 2, RoundingMode.HALF_UP);
    }

    @Override
    @Transactional(readOnly = true)
    public ConsumptionResponse consumption(Long memberId, YearMonth month) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado: " + memberId));
        int included = member.getPlan().getIncludedHoursPerMonth();
        BigDecimal used = usedHours(memberId, month);
        BigDecimal includedHours = BigDecimal.valueOf(included).setScale(2);
        BigDecimal remaining = includedHours.subtract(used).max(BigDecimal.ZERO);
        BigDecimal overage = used.subtract(includedHours).max(BigDecimal.ZERO);
        return new ConsumptionResponse(memberId, month.toString(), included, used, remaining, overage);
    }
}
