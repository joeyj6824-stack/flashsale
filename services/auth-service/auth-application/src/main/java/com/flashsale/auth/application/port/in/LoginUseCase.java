package com.flashsale.auth.application.port.in;

import com.flashsale.auth.application.common.Result;
import com.flashsale.auth.application.dto.LoginCommand;
import com.flashsale.auth.application.dto.TokenPair;
import com.flashsale.auth.application.error.LoginError;

public interface LoginUseCase {

    Result<TokenPair, LoginError> login(LoginCommand command);
}
