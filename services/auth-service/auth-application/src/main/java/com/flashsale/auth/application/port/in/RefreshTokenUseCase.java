package com.flashsale.auth.application.port.in;

import com.flashsale.auth.application.common.Result;
import com.flashsale.auth.application.dto.RefreshTokenCommand;
import com.flashsale.auth.application.dto.TokenPair;
import com.flashsale.auth.application.error.RefreshTokenError;

public interface RefreshTokenUseCase {

    Result<TokenPair, RefreshTokenError> refresh(RefreshTokenCommand command);
}
