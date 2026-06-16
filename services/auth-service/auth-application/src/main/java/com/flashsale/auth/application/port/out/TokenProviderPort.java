package com.flashsale.auth.application.port.out;

import com.flashsale.auth.domain.model.UserId;

public interface TokenProviderPort {

    String generateToken(UserId userId);

    UserId parseUserId(String token);
}
