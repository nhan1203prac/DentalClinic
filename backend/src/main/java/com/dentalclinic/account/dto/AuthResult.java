package com.dentalclinic.account.dto;

import lombok.AllArgsConstructor;
import lombok.Getter;

@Getter
@AllArgsConstructor
public class AuthResult {
    private final TokenResponse body;
    private final String refreshToken;
}
