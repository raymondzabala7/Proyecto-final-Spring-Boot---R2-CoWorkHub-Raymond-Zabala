package com.coworkhub.business.service;

import com.coworkhub.business.dto.MemberRequest;
import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.business.dto.MemberUpdateRequest;
import com.coworkhub.persistence.entity.MemberStatus;

import java.util.List;

public interface MemberService {
    List<MemberResponse> findAll(String name, MemberStatus status);
    MemberResponse findById(Long id);
    MemberResponse create(MemberRequest request);
    MemberResponse update(Long id, MemberUpdateRequest request);
    MemberResponse suspend(Long id);
    MemberResponse activate(Long id);
    void delete(Long id);
}
