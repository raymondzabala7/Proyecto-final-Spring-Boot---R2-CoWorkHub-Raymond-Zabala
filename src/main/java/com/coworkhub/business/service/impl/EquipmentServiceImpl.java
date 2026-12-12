package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.EquipmentRequest;
import com.coworkhub.business.dto.EquipmentResponse;
import com.coworkhub.business.exception.BusinessException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.Mappers;
import com.coworkhub.business.service.EquipmentService;
import com.coworkhub.persistence.entity.Equipment;
import com.coworkhub.persistence.repository.EquipmentRepository;
import com.coworkhub.persistence.repository.RoomRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class EquipmentServiceImpl implements EquipmentService {

    private final EquipmentRepository equipmentRepository;
    private final RoomRepository roomRepository;

    @Override
    @Transactional(readOnly = true)
    public List<EquipmentResponse> findAll() {
        return equipmentRepository.findAll().stream().map(Mappers::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public EquipmentResponse findById(Long id) {
        return Mappers.toResponse(get(id));
    }

    @Override
    @Transactional
    public EquipmentResponse create(EquipmentRequest request) {
        String name = request.name().trim();
        if (equipmentRepository.existsByName(name)) {
            throw new BusinessException("RN-11", "Ya existe un equipamiento con ese nombre");
        }
        Equipment equipment = new Equipment();
        equipment.setName(name);
        return Mappers.toResponse(equipmentRepository.save(equipment));
    }

    @Override
    @Transactional
    public EquipmentResponse update(Long id, EquipmentRequest request) {
        Equipment equipment = get(id);
        String name = request.name().trim();
        if (equipmentRepository.existsByNameAndIdNot(name, id)) {
            throw new BusinessException("RN-11", "Ya existe un equipamiento con ese nombre");
        }
        equipment.setName(name);
        return Mappers.toResponse(equipment);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Equipment equipment = get(id);
        if (roomRepository.existsByEquipmentId(id)) {
            throw new BusinessException("RN-12", "No se puede eliminar un equipamiento usado en salas");
        }
        equipmentRepository.delete(equipment);
    }

    private Equipment get(Long id) {
        return equipmentRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Equipamiento no encontrado: " + id));
    }
}
