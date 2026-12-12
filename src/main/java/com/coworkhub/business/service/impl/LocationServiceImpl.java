package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.LocationRequest;
import com.coworkhub.business.dto.LocationResponse;
import com.coworkhub.business.exception.BadRequestException;
import com.coworkhub.business.exception.BusinessException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.Mappers;
import com.coworkhub.business.service.LocationService;
import com.coworkhub.persistence.entity.Location;
import com.coworkhub.persistence.repository.LocationRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class LocationServiceImpl implements LocationService {

    private final LocationRepository locationRepository;
    private final RoomRepository roomRepository;

    @Override
    @Transactional(readOnly = true)
    public List<LocationResponse> findAll() {
        return locationRepository.findAll().stream().map(Mappers::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public LocationResponse findById(Long id) {
        return Mappers.toResponse(get(id));
    }

    @Override
    @Transactional
    public LocationResponse create(LocationRequest request) {
        Location location = new Location();
        apply(location, request);
        return Mappers.toResponse(locationRepository.save(location));
    }

    @Override
    @Transactional
    public LocationResponse update(Long id, LocationRequest request) {
        Location location = get(id);
        apply(location, request);
        return Mappers.toResponse(location);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Location location = get(id);
        if (roomRepository.existsByLocationId(id)) {
            throw new BusinessException("RN-12", "No se puede eliminar una sede que tiene salas");
        }
        locationRepository.delete(location);
    }

    private Location get(Long id) {
        return locationRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Sede no encontrada: " + id));
    }

    private void apply(Location location, LocationRequest r) {
        if (!r.openingTime().isBefore(r.closingTime())) {
            throw new BadRequestException("La hora de apertura debe ser anterior a la de cierre");
        }
        location.setName(r.name().trim());
        location.setCity(r.city().trim());
        location.setAddress(r.address().trim());
        location.setOpeningTime(r.openingTime());
        location.setClosingTime(r.closingTime());
    }
}
