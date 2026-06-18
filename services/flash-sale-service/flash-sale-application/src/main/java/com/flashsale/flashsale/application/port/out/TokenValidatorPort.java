package com.flashsale.flashsale.application.port.out;

import com.flashsale.domain.model.UserId;

public interface TokenValidatorPort {

    UserId parseAccessToken(String token);
}
