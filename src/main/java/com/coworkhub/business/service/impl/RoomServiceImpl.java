package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.RoomRequest;
import com.coworkhub.business.dto.RoomResponse;
import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.exception.BusinessException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.Mappers;
import com.coworkhub.business.service.RoomService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.entity.Room;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RoomServiceImpl implements RoomService {

    private final RoomRepository roomRepository;
    private final LocationRepository locationRepository;
    private final EquipmentRepository equipmentRepository;
    private final BookingRepository bookingRepository;

    @Override
    @Transactional(readOnly = true)
    public List<RoomResponse> findAll(Long locationId) {
        List<Room> rooms = locationId == null ? roomRepository.findAll() : roomRepository.findByLocationId(locationId);
        return rooms.stream().map(Mappers::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public RoomResponse findById(Long id) {
        return Mappers.toResponse(get(id));
    }

    @Override
    @Transactional
    public RoomResponse create(RoomRequest request) {
        String name = request.name().trim();
        if (roomRepository.existsByLocationIdAndName(request.locationId(), name)) {
            throw new BusinessException("RN-11", "Ya existe una sala con ese nombre en la sede");
        }
        Room room = new Room();
        apply(room, request, name);
        return Mappers.toResponse(roomRepository.save(room));
    }

    @Override
    @Transactional
    public RoomResponse update(Long id, RoomRequest request) {
        Room room = get(id);
        String name = request.name().trim();
        if (roomRepository.existsByLocationIdAndNameAndIdNot(request.locationId(), name, id)) {
            throw new BusinessException("RN-11", "Ya existe una sala con ese nombre en la sede");
        }
        apply(room, request, name);
        return Mappers.toResponse(room);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Room room = get(id);
        if (bookingRepository.existsByRoomId(id)) {
            throw new BusinessException("RN-12", "No se puede eliminar una sala que tiene reservas");
        }
        roomRepository.delete(room);
    }

    private Room get(Long id) {
        return roomRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sala no encontrada: " + id));
    }

    private void apply(Room room, RoomRequest r, String name) {
        Location location = locationRepository.findById(r.locationId())
                .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada: " + r.locationId()));
        Set<Equipment> equipment = new HashSet<>();
        if (r.equipmentIds() != null && !r.equipmentIds().isEmpty()) {
            equipment.addAll(equipmentRepository.findAllById(r.equipmentIds()));
            if (equipment.size() != r.equipmentIds().size()) {
                throw new BadRequestException("Alguno de los equipamientos indicados no existe");
            }
        }
        room.setName(name);
        room.setType(r.type());
        room.setCapacity(r.capacity());
        room.setHourlyRate(r.hourlyRate());
        room.setActive(r.active() == null || r.active());
        room.setLocation(location);
        room.getEquipment().clear();
        room.getEquipment().addAll(equipment);
    }
}
