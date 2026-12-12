package com.coworkhub.business.mapper;

import com.coworkhub.business.dto.*;
import com.coworkhub.persistence.entity.*;

import java.util.Comparator;

/** Conversión entidad -> DTO de salida. Se usa siempre dentro de una transacción. */
public final class Mappers {

    private Mappers() {
    }

    public static LocationResponse toResponse(Location l) {
        return new LocationResponse(l.getId(), l.getName(), l.getCity(), l.getAddress(),
                l.getOpeningTime(), l.getClosingTime());
    }

    public static EquipmentResponse toResponse(Equipment e) {
        return new EquipmentResponse(e.getId(), e.getName());
    }

    public static AdditionalServiceResponse toResponse(AdditionalService s) {
        return new AdditionalServiceResponse(s.getId(), s.getName(), s.getUnitPrice());
    }

    public static PlanResponse toResponse(MembershipPlan p) {
        return new PlanResponse(p.getId(), p.getName(), p.getIncludedHoursPerMonth(),
                p.getOverageDiscount(), p.getMaxActiveBookings());
    }

    public static RoomResponse toResponse(Room r) {
        return new RoomResponse(r.getId(), r.getName(), r.getType(), r.getCapacity(), r.getHourlyRate(),
                r.isActive(), r.getLocation().getId(), r.getLocation().getName(),
                r.getEquipment().stream().sorted(Comparator.comparing(Equipment::getId))
                        .map(Mappers::toResponse).toList());
    }

    public static MemberResponse toResponse(Member m) {
        return new MemberResponse(m.getId(), m.getDocumentNumber(), m.getFullName(), m.getEmail(), m.getStatus(),
                m.getPlan().getId(), m.getPlan().getName(),
                m.getAccount() == null ? null : m.getAccount().getUsername());
    }

    public static BookingResponse toResponse(Booking b) {
        return new BookingResponse(b.getId(), b.getRoom().getId(), b.getRoom().getName(),
                b.getMember().getId(), b.getMember().getFullName(), b.getStartTime(), b.getEndTime(),
                b.getAttendees(), b.getStatus(), b.getRoomCost(), b.getServicesCost(), b.getTotalCost(),
                b.getCancellationFee(),
                b.getItems().stream().map(i -> new BookingItemResponse(i.getService().getId(),
                        i.getService().getName(), i.getQuantity(), i.getAppliedUnitPrice())).toList());
    }
}
