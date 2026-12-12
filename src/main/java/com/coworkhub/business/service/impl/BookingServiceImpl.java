package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.BookingRequest;
import com.coworkhub.business.dto.BookingResponse;
import com.coworkhub.business.dto.BookingServiceRequest;
import com.coworkhub.business.exception.BusinessException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.Mappers;
import com.coworkhub.business.rules.PricingRules;
import com.coworkhub.business.service.BookingService;
import com.coworkhub.business.service.ConsumptionService;
import com.coworkhub.persistence.entity.*;
import com.coworkhub.persistence.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Clock;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
@RequiredArgsConstructor
public class BookingServiceImpl implements BookingService {

    private static final List<BookingStatus> ACTIVE = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);

    private final BookingRepository bookingRepository;
    private final RoomRepository roomRepository;
    private final MemberRepository memberRepository;
    private final AdditionalServiceRepository serviceRepository;
    private final ConsumptionService consumptionService;
    private final Clock clock;

    @Override
    @Transactional
    public BookingResponse create(BookingRequest r, Long memberId) {
        Member member = memberRepository.findById(memberId)
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado: " + memberId));
        if (member.getStatus() != MemberStatus.ACTIVE) { // RN-05
            throw new BusinessException("RN-05", "Solo puede reservar un miembro activo");
        }
        // Bloqueo de la fila de la sala: serializa solicitudes simultáneas (RN-01)
        Room room = roomRepository.findByIdForUpdate(r.roomId())
                .orElseThrow(() -> new ResourceNotFoundException("Sala no encontrada: " + r.roomId()));

        if (!room.isActive()) { // RN-04
            throw new BusinessException("RN-04", "La sala no está activa");
        }
        if (r.attendees() > room.getCapacity()) {
            throw new BusinessException("RN-04", "Los asistentes superan la capacidad de la sala (" + room.getCapacity() + ")");
        }

        LocalDateTime start = r.startTime();
        LocalDateTime end = r.endTime();
        validateDuration(start, end); // RN-02
        validateSchedule(room.getLocation(), start, end); // RN-03

        LocalDateTime now = LocalDateTime.now(clock);
        long activeFuture = bookingRepository.countByMemberIdAndStatusInAndStartTimeAfter(memberId, ACTIVE, now);
        if (activeFuture >= member.getPlan().getMaxActiveBookings()) { // RN-06
            throw new BusinessException("RN-06", "El miembro alcanzó el máximo de reservas activas de su plan ("
                    + member.getPlan().getMaxActiveBookings() + ")");
        }
        if (bookingRepository.existsOverlap(room.getId(), start, end, ACTIVE)) { // RN-01
            throw new BusinessException("RN-01", "La sala ya está reservada en ese horario");
        }

        Booking booking = new Booking();
        booking.setRoom(room);
        booking.setMember(member);
        booking.setStartTime(start);
        booking.setEndTime(end);
        booking.setAttendees(r.attendees());
        booking.setStatus(BookingStatus.PENDING);

        // RN-07: costo de la sala según horas incluidas en el plan
        BigDecimal hours = BigDecimal.valueOf(Duration.between(start, end).toMinutes())
                .divide(BigDecimal.valueOf(60), 4, RoundingMode.HALF_UP);
        BigDecimal used = consumptionService.usedHours(memberId, YearMonth.from(start));
        BigDecimal remaining = BigDecimal.valueOf(member.getPlan().getIncludedHoursPerMonth()).subtract(used);
        booking.setRoomCost(PricingRules.roomCost(hours, remaining, room.getHourlyRate(),
                member.getPlan().getOverageDiscount()));

        if (r.services() != null) {
            Map<Long, Integer> merged = new LinkedHashMap<>();
            r.services().forEach(s -> merged.merge(s.serviceId(), s.quantity(), Integer::sum));
            merged.forEach((serviceId, qty) -> addItem(booking, getService(serviceId), qty));
        }
        recalculate(booking);
        return Mappers.toResponse(bookingRepository.save(booking));
    }

    @Override
    @Transactional(readOnly = true)
    public BookingResponse findById(Long id) {
        return Mappers.toResponse(get(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<BookingResponse> search(Long memberId, Long roomId, LocalDate date, BookingStatus status) {
        List<Booking> base;
        if (memberId != null) {
            base = bookingRepository.findByMemberId(memberId);
        } else if (roomId != null && date != null) {
            base = bookingRepository.findByRoomIdAndStartTimeGreaterThanEqualAndStartTimeLessThan(
                    roomId, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        } else if (status != null) {
            base = bookingRepository.findByStatus(status);
        } else {
            base = bookingRepository.findAll();
        }
        return base.stream()
                .filter(b -> roomId == null || b.getRoom().getId().equals(roomId))
                .filter(b -> date == null || b.getStartTime().toLocalDate().equals(date))
                .filter(b -> status == null || b.getStatus() == status)
                .map(Mappers::toResponse)
                .toList();
    }

    @Override
    @Transactional
    public BookingResponse addService(Long bookingId, BookingServiceRequest r) {
        Booking booking = get(bookingId);
        requirePending(booking);
        addItem(booking, getService(r.serviceId()), r.quantity());
        recalculate(booking);
        return Mappers.toResponse(booking);
    }

    @Override
    @Transactional
    public BookingResponse removeService(Long bookingId, Long serviceId) {
        Booking booking = get(bookingId);
        requirePending(booking);
        boolean removed = booking.getItems().removeIf(i -> i.getService().getId().equals(serviceId));
        if (!removed) {
            throw new ResourceNotFoundException("La reserva no tiene ese servicio: " + serviceId);
        }
        recalculate(booking);
        return Mappers.toResponse(booking);
    }

    @Override
    @Transactional
    public BookingResponse confirm(Long id) {
        Booking booking = get(id);
        if (booking.getStatus() != BookingStatus.PENDING) { // RN-09
            throw new BusinessException("RN-09", "Solo se puede confirmar una reserva PENDING");
        }
        booking.setStatus(BookingStatus.CONFIRMED);
        return Mappers.toResponse(booking);
    }

    @Override
    @Transactional
    public BookingResponse cancel(Long id) {
        Booking booking = get(id);
        if (booking.getStatus() != BookingStatus.PENDING && booking.getStatus() != BookingStatus.CONFIRMED) { // RN-09
            throw new BusinessException("RN-09", "Solo se puede cancelar una reserva PENDING o CONFIRMED");
        }
        BigDecimal fee = PricingRules.cancellationFee(LocalDateTime.now(clock), booking.getStartTime(),
                booking.getRoomCost()); // RN-08
        booking.setCancellationFee(fee);
        booking.setStatus(BookingStatus.CANCELLED); // al cancelar las horas se devuelven: CANCELLED no consume
        return Mappers.toResponse(booking);
    }

    @Override
    @Transactional
    public BookingResponse complete(Long id) {
        Booking booking = get(id);
        if (booking.getStatus() != BookingStatus.CONFIRMED) { // RN-09
            throw new BusinessException("RN-09", "Solo se puede completar una reserva CONFIRMED");
        }
        booking.setStatus(BookingStatus.COMPLETED);
        return Mappers.toResponse(booking);
    }

    // ---------- helpers ----------

    private Booking get(Long id) {
        return bookingRepository.findDetailedById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Reserva no encontrada: " + id));
    }

    private AdditionalService getService(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Servicio adicional no encontrado: " + id));
    }

    private void requirePending(Booking booking) {
        if (booking.getStatus() != BookingStatus.PENDING) { // RN-10
            throw new BusinessException("RN-10", "Los servicios solo se modifican mientras la reserva está PENDING");
        }
    }

    private void addItem(Booking booking, AdditionalService service, int quantity) {
        BookingItem existing = booking.getItems().stream()
                .filter(i -> i.getService().getId().equals(service.getId())).findFirst().orElse(null);
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + quantity);
            return;
        }
        BookingItem item = new BookingItem();
        item.setBooking(booking);
        item.setService(service);
        item.setQuantity(quantity);
        item.setAppliedUnitPrice(service.getUnitPrice()); // precio vigente al agregarlo (RN-07)
        booking.getItems().add(item);
    }

    private void recalculate(Booking booking) {
        BigDecimal services = booking.getItems().stream()
                .map(i -> i.getAppliedUnitPrice().multiply(BigDecimal.valueOf(i.getQuantity())))
                .reduce(BigDecimal.ZERO, BigDecimal::add).setScale(2, RoundingMode.HALF_UP);
        booking.setServicesCost(services);
        booking.setTotalCost(booking.getRoomCost().add(services));
    }

    private void validateDuration(LocalDateTime start, LocalDateTime end) {
        long minutes = Duration.between(start, end).toMinutes();
        if (!start.toLocalDate().equals(end.toLocalDate())) {
            throw new BusinessException("RN-02", "La reserva debe empezar y terminar el mismo día");
        }
        if (minutes < 30 || minutes > 480 || minutes % 30 != 0) {
            throw new BusinessException("RN-02", "La reserva dura entre 30 min y 8 h, en múltiplos de 30 min");
        }
    }

    private void validateSchedule(Location location, LocalDateTime start, LocalDateTime end) {
        if (start.toLocalTime().isBefore(location.getOpeningTime())
                || end.toLocalTime().isAfter(location.getClosingTime())) {
            throw new BusinessException("RN-03", "La reserva debe caer dentro del horario de la sede ("
                    + location.getOpeningTime() + " - " + location.getClosingTime() + ")");
        }
        LocalDateTime now = LocalDateTime.now(clock);
        if (!start.isAfter(now)) {
            throw new BusinessException("RN-03", "La reserva debe ser futura");
        }
        if (start.isBefore(now.plusHours(1))) {
            throw new BusinessException("RN-03", "La reserva debe hacerse con al menos 1 hora de anticipación");
        }
    }
}
