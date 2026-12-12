package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.MemberRequest;
import com.coworkhub.business.dto.MemberResponse;
import com.coworkhub.business.dto.MemberUpdateRequest;
import com.coworkhub.business.exception.BusinessException;
import com.coworkhub.business.exception.ResourceNotFoundException;
import com.coworkhub.business.mapper.Mappers;
import com.coworkhub.business.service.MemberService;
import com.coworkhub.persistence.entity.*;
import com.coworkhub.persistence.repository.BookingRepository;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.MembershipPlanRepository;
import com.coworkhub.persistence.repository.UserAccountRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class MemberServiceImpl implements MemberService {

    private final MemberRepository memberRepository;
    private final MembershipPlanRepository planRepository;
    private final UserAccountRepository accountRepository;
    private final BookingRepository bookingRepository;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public List<MemberResponse> findAll(String name, MemberStatus status) {
        boolean hasName = name != null && !name.isBlank();
        List<Member> members;
        if (hasName && status != null) {
            members = memberRepository.findByFullNameContainingIgnoreCaseAndStatus(name.trim(), status);
        } else if (hasName) {
            members = memberRepository.findByFullNameContainingIgnoreCase(name.trim());
        } else if (status != null) {
            members = memberRepository.findByStatus(status);
        } else {
            members = memberRepository.findAll();
        }
        return members.stream().map(Mappers::toResponse).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MemberResponse findById(Long id) {
        return Mappers.toResponse(get(id));
    }

    @Override
    @Transactional
    public MemberResponse create(MemberRequest r) {
        if (memberRepository.existsByDocumentNumber(r.documentNumber().trim())) {
            throw new BusinessException("RN-11", "Ya existe un miembro con ese documento");
        }
        if (memberRepository.existsByEmail(r.email().trim())) {
            throw new BusinessException("RN-11", "Ya existe un miembro con ese email");
        }
        if (accountRepository.existsByUsername(r.username().trim())) {
            throw new BusinessException("RN-11", "Ya existe un usuario con ese nombre");
        }
        MembershipPlan plan = getPlan(r.planId());

        UserAccount account = new UserAccount();
        account.setUsername(r.username().trim());
        account.setPassword(passwordEncoder.encode(r.password()));
        account.setRole(Role.MEMBER);

        Member member = new Member();
        member.setDocumentNumber(r.documentNumber().trim());
        member.setFullName(r.fullName().trim());
        member.setEmail(r.email().trim());
        member.setStatus(MemberStatus.ACTIVE);
        member.setPlan(plan);
        member.setAccount(account);
        return Mappers.toResponse(memberRepository.save(member));
    }

    @Override
    @Transactional
    public MemberResponse update(Long id, MemberUpdateRequest r) {
        Member member = get(id);
        if (memberRepository.existsByEmailAndIdNot(r.email().trim(), id)) {
            throw new BusinessException("RN-11", "Ya existe un miembro con ese email");
        }
        member.setFullName(r.fullName().trim());
        member.setEmail(r.email().trim());
        member.setPlan(getPlan(r.planId()));
        return Mappers.toResponse(member);
    }

    @Override
    @Transactional
    public MemberResponse suspend(Long id) {
        Member member = get(id);
        member.setStatus(MemberStatus.SUSPENDED);
        return Mappers.toResponse(member);
    }

    @Override
    @Transactional
    public MemberResponse activate(Long id) {
        Member member = get(id);
        member.setStatus(MemberStatus.ACTIVE);
        return Mappers.toResponse(member);
    }

    @Override
    @Transactional
    public void delete(Long id) {
        Member member = get(id);
        if (bookingRepository.existsByMemberId(id)) {
            throw new BusinessException("RN-12", "No se puede eliminar un miembro que tiene reservas");
        }
        memberRepository.delete(member); // elimina también su cuenta (cascade)
    }

    private Member get(Long id) {
        return memberRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Miembro no encontrado: " + id));
    }

    private MembershipPlan getPlan(Long planId) {
        return planRepository.findById(planId)
                .orElseThrow(() -> new ResourceNotFoundException("Plan no encontrado: " + planId));
    }
}
