package com.flashsale.auth.infrastructure.adapter.out.otp;

import com.flashsale.auth.application.port.out.OtpSenderPort;
import com.flashsale.auth.domain.model.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class ConsoleOtpSenderAdapter implements OtpSenderPort {

    private static final Logger log = LoggerFactory.getLogger(ConsoleOtpSenderAdapter.class);

    @Override
    public void sendOtp(Identifier identifier, String otpCode) {
        log.info("OTP for {}: {}", identifier.value(), otpCode);
    }
}
