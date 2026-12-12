package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.PlanRequest;
import com.coworkhub.business.dto.PlanResponse;
import com.coworkhub.business.exception.BusinessException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.Mappers;
import com.coworkhub.business.service.PlanService;
import com.coworkhub.persistence.entity.MembershipPlan;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class PlanServiceImpl implements PlanService {

    private final MembershipPlanRepository planRepository;
    private final MemberRepository memberRepository;

    @Override
    @Transactional(readOnly = true)
    public List<PlanResponse> findAll() {
        return planRepository.findAll().stream().map(Mappers::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public PlanResponse findById(Long id) {
        return Mappers.toResponse(get(id));
    }

    @Override
    @Transactional
    public PlanResponse create(PlanRequest request) {
        String name = request.name().trim();
        if (planRepository.existsByName(name)) {
            throw new BusinessException("RN-11", "Ya existe un plan con ese nombre");
        }
        MembershipPlan plan = new MembershipPlan();
        apply(plan, request, name);
        return Mappers.toResponse(planRepository.save(plan));
    }

    @Override
    @Transactional
    public PlanResponse update(Long id, PlanRequest request) {
        MembershipPlan plan = get(id);
        String name = request.name().trim();
        if (planRepository.existsByNameAndIdNot(name, id)) {
            throw new BusinessException("RN-11", "Ya existe un plan con ese nombre");
        }
        apply(plan, request, name);
        return Mappers.toResponse(plan);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        MembershipPlan plan = get(id);
        if (memberRepository.existsByPlanId(id)) {
            throw new BusinessException("RN-12", "No se puede eliminar un plan que tiene miembros");
        }
        planRepository.delete(plan);
    }

    private MembershipPlan get(Long id) {
        return planRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Plan no encontrado: " + id));
    }

    private void apply(MembershipPlan plan, PlanRequest r, String name) {
        plan.setName(name);
        plan.setIncludedHoursPerMonth(r.includedHoursPerMonth());
        plan.setOverageDiscount(r.overageDiscount());
        plan.setMaxActiveBookings(r.maxActiveBookings());
    }
}
