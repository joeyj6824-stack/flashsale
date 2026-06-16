package com.flashsale.auth.application.port.in;

import com.flashsale.auth.application.dto.VerifyOtpCommand;

public interface VerifyOtpUseCase {

    String verify(VerifyOtpCommand command);
}
