package com.inmobiliaria.terrenos.infrastructure.security;

import lombok.Getter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.userdetails.User;

import java.util.Collection;

/**
 * Implementación de UserDetails que conserva el ID de usuario y tenantId
 * para resolverlos de forma segura sin consultas adicionales.
 */
@Getter
public class CustomUserDetails extends User {

    private final Long id;
    private final Long tenantId;

    public CustomUserDetails(
            Long id,
            Long tenantId,
            String username,
            String password,
            boolean enabled,
            boolean accountNonExpired,
            boolean credentialsNonExpired,
            boolean accountNonLocked,
            Collection<? extends GrantedAuthority> authorities
    ) {
        super(username, password, enabled, accountNonExpired, credentialsNonExpired, accountNonLocked, authorities);
        this.id = id;
        this.tenantId = tenantId;
    }
}
