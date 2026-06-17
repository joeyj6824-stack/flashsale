package com.flashsale.auth.infrastructure.adapter.in.web.security;

import com.flashsale.auth.domain.model.UserId;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.authority.AuthorityUtils;

public class JwtAuthentication extends AbstractAuthenticationToken {

    private final UserId userId;
    private final String token;

    public JwtAuthentication(UserId userId, String token) {
        super(AuthorityUtils.NO_AUTHORITIES);
        this.userId = userId;
        this.token = token;
        setAuthenticated(true);
    }

    @Override
    public Object getCredentials() {
        return token;
    }

    @Override
    public Object getPrincipal() {
        return userId;
    }
}
