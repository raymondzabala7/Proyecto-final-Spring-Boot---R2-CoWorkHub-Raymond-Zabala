package com.coworkhub.business.service;

import com.coworkhub.business.dto.RoomResponse;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Set;

public interface AvailabilityService {
    List<RoomResponse> findFreeRooms(Long locationId, LocalDate date, LocalTime from, LocalTime to,
                                     Integer minCapacity, Set<Long> equipmentIds);
}
