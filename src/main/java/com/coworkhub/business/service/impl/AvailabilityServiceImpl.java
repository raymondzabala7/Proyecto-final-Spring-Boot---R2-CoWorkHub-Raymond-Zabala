package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.Mappers;
import com.coworkhub.business.service.AvailabilityService;
import com.coworkhub.persistence.entity.BookingStatus;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AvailabilityServiceImpl implements AvailabilityService {

    private final RoomRepository roomRepository;
    private final LocationRepository locationRepository;

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> findFreeRooms(Long locationId, LocalDate date, LocalTime from, LocalTime to,
                                            Integer minCapacity, Set<Long> equipmentIds) {
        Location location = locationRepository.findById(locationId)
                .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada: " + locationId));
        if (!from.isBefore(to)) {
            throw new BadRequestException("La hora de inicio debe ser anterior a la hora de fin");
        }
        if (from.isBefore(location.getOpeningTime()) || to.isAfter(location.getClosingTime())) {
            return List.of(); // fuera del horario de la sede no hay salas disponibles
        }
        LocalDateTime start = date.atTime(from);
        LocalDateTime end = date.atTime(to);
        return roomRepository.findFreeRooms(locationId, start, end,
                        List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED)).stream()
                .filter(r -> minCapacity == null || r.getCapacity() >= minCapacity)
                .filter(r -> equipmentIds == null || equipmentIds.isEmpty()
                        || r.getEquipment().stream().map(Equipment::getId).collect(Collectors.toSet())
                        .containsAll(equipmentIds))
                .map(Mappers::toResponse)
                .toList();
    }
}
