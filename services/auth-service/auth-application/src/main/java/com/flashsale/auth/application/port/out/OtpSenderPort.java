package com.flashsale.auth.application.port.out;

import com.flashsale.auth.domain.model.Identifier;

public interface OtpSenderPort {

    void sendOtp(Identifier identifier, String otpCode);
}
