package com.flashsale.auth.application.port.out;

import com.flashsale.auth.application.dto.TokenPair;
import com.flashsale.auth.domain.model.UserId;

public interface TokenProviderPort {

    TokenPair generateTokenPair(UserId userId);

    UserId parseAccessToken(String token);

    UserId parseRefreshToken(String token);
}
