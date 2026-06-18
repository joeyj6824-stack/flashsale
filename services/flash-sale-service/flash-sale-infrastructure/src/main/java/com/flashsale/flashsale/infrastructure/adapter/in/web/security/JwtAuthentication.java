package com.flashsale.flashsale.infrastructure.adapter.in.web.security;

import com.flashsale.domain.model.UserId;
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
    public UserId getPrincipal() {
        return userId;
    }
}
