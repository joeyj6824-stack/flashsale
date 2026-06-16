package com.flashsale.auth.application.port.in;

import com.flashsale.auth.application.dto.LoginCommand;

public interface LoginUseCase {

    String login(LoginCommand command);
}
