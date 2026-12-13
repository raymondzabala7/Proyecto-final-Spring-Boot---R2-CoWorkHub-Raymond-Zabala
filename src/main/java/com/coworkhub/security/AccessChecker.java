package com.coworkhub.security;

import com.coworkhub.persistence.repository.BookingRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Component;

/**
 * Verifica que un MEMBER solo acceda a sus propios datos. Se usa desde @PreAuthorize:
 * {@code hasAnyRole('ADMIN','RECEPTIONIST') or @access.isOwnMember(authentication, #id)}.
 */
@Component("access")
public class AccessChecker {

    private final BookingRepository bookingRepository;

    public AccessChecker(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public boolean isOwnMember(Authentication auth, Long memberId) {
        Long own = SecurityUtils.currentMemberId(auth);
        return SecurityUtils.isMember(auth) && own != null && own.equals(memberId);
    }

    /** Si la reserva no existe devuelve true para que el servicio responda 404 en lugar de 403. */
    public boolean ownsBooking(Authentication auth, Long bookingId) {
        Long own = SecurityUtils.currentMemberId(auth);
        if (!SecurityUtils.isMember(auth) || own == null) {
            return false;
        }
        return bookingRepository.findById(bookingId)
                .map(b -> b.getMember().getId().equals(own))
                .orElse(true);
    }
}
