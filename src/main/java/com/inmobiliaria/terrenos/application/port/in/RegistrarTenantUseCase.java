package com.inmobiliaria.terrenos.application.port.in;

import com.inmobiliaria.terrenos.application.dto.auth.AuthResponse;
import com.inmobiliaria.terrenos.application.dto.auth.RegisterRequest;

/**
 * Puerto de entrada segregado para el registro de nuevos tenants y administradores (ISP).
 */
public interface RegistrarTenantUseCase {

    AuthResponse register(RegisterRequest request);
}
