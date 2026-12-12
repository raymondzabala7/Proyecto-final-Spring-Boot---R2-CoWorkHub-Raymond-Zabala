package com.coworkhub.business.dto;


public record LoginResponse(String token, String tokenType, long expiresIn) {
}
