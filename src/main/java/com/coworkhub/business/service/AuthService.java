package com.coworkhub.business.service;

import com.coworkhub.business.dto.LoginRequest;
import com.coworkhub.business.dto.LoginResponse;

public interface AuthService {
    LoginResponse login(LoginRequest request);
}
