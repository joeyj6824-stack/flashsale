package com.flashsale.auth.application.port.in;

import com.flashsale.auth.application.dto.RegisterCommand;

public interface RegisterUserUseCase {

    void register(RegisterCommand command);
}
