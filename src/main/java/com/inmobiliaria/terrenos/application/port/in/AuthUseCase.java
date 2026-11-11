package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.auth.AuthResponse;
import com.inmobiliaria.terrenos.application.dto.auth.LoginRequest;
import com.inmobiliaria.terrenos.application.dto.auth.RefreshTokenRequest;

/**
 * Puerto de entrada para autenticación y renovación de tokens (ISP).
 */
public interface AuthUseCase extends RegistrarTenantUseCase {

    AuthResponse login(LoginRequest request);

    AuthResponse refreshToken(RefreshTokenRequest request);
}
