package com.coworkhub.business.service;

import com.coworkhub.business.dto.PlanRequest;
import com.coworkhub.business.dto.PlanResponse;

import java.util.List;

public interface PlanService {
    List<PlanResponse> findAll();
    PlanResponse findById(Long id);
    PlanResponse create(PlanRequest request);
    PlanResponse update(Long id, PlanRequest request);
    void delete(Long id);
}
