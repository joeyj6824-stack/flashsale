package com.flashsale.auth.application.port.in;

import com.flashsale.auth.application.common.Result;
import com.flashsale.auth.application.error.LogoutError;

public interface LogoutUseCase {

    Result<Void, LogoutError> logout(String authorizationHeader);
}
