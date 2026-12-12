package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.AdditionalServiceRequest;
import com.coworkhub.business.dto.AdditionalServiceResponse;
import com.coworkhub.business.exception.BusinessException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.Mappers;
import com.coworkhub.business.service.AdditionalServiceService;
import com.coworkhub.persistence.entity.AdditionalService;
import com.coworkhub.persistence.repository.AdditionalServiceRepository;
import com.coworkhub.persistence.repository.BookingItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class AdditionalServiceServiceImpl implements AdditionalServiceService {

    private final AdditionalServiceRepository serviceRepository;
    private final BookingItemRepository itemRepository;

    @Override
    @Transactional(readOnly = true)
    public List<AdditionalServiceResponse> findAll() {
        return serviceRepository.findAll().stream().map(Mappers::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AdditionalServiceResponse findById(Long id) {
        return Mappers.toResponse(get(id));
    }

    @Override
    @Transactional
    public AdditionalServiceResponse create(AdditionalServiceRequest request) {
        String name = request.name().trim();
        if (serviceRepository.existsByName(name)) {
            throw new BusinessException("RN-11", "Ya existe un servicio con ese nombre");
        }
        AdditionalService service = new AdditionalService();
        service.setName(name);
        service.setUnitPrice(request.unitPrice());
        return Mappers.toResponse(serviceRepository.save(service));
    }

    @Override
    @Transactional
    public AdditionalServiceResponse update(Long id, AdditionalServiceRequest request) {
        AdditionalService service = get(id);
        String name = request.name().trim();
        if (serviceRepository.existsByNameAndIdNot(name, id)) {
            throw new BusinessException("RN-11", "Ya existe un servicio con ese nombre");
        }
        service.setName(name);
        service.setUnitPrice(request.unitPrice());
        return Mappers.toResponse(service);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        AdditionalService service = get(id);
        if (itemRepository.existsByServiceId(id)) {
            throw new BusinessException("RN-12", "No se puede eliminar un servicio que ya fue usado en reservas");
        }
        serviceRepository.delete(service);
    }

    private AdditionalService get(Long id) {
        return serviceRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Servicio adicional no encontrado: " + id));
    }
}
