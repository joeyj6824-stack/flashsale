package com.flashsale.auth.application.port.in;

import com.flashsale.auth.application.common.Result;
import com.flashsale.auth.application.dto.RegisterCommand;
import com.flashsale.auth.application.error.RegisterUserError;

public interface RegisterUserUseCase {

    Result<Void, RegisterUserError> register(RegisterCommand command);
}
