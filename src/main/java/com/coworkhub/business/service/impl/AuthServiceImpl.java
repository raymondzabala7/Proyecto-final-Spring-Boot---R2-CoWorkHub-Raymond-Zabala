package com.coworkhub.business.service.impl;

import com.coworkhub.business.dto.LoginRequest;
import com.coworkhub.business.dto.LoginResponse;
import com.coworkhub.business.exception.InvalidCredentialsException;
import com.coworkhub.business.service.AuthService;
import com.coworkhub.persistence.entity.Member;
import com.coworkhub.persistence.entity.UserAccount;
import com.coworkhub.persistence.repository.MemberRepository;
import com.coworkhub.persistence.repository.UserAccountRepository;
import com.coworkhub.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class AuthServiceImpl implements AuthService {

    private final UserAccountRepository accountRepository;
    private final MemberRepository memberRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    @Override
    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        UserAccount account = accountRepository.findByUsername(request.username().trim())
                .orElseThrow(InvalidCredentialsException::new);
        if (!passwordEncoder.matches(request.password(), account.getPassword())) {
            throw new InvalidCredentialsException();
        }
        Long memberId = memberRepository.findByAccountId(account.getId()).map(Member::getId).orElse(null);
        String token = jwtService.generate(account.getUsername(), account.getRole().name(), memberId);
        return new LoginResponse(token, "Bearer", jwtService.getExpirationSeconds());
    }
}
