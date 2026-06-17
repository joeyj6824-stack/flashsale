package com.flashsale.auth.application.port.in;

import com.flashsale.auth.application.common.Result;
import com.flashsale.auth.application.dto.TokenPair;
import com.flashsale.auth.application.dto.VerifyOtpCommand;
import com.flashsale.auth.application.error.VerifyOtpError;

public interface VerifyOtpUseCase {

    Result<TokenPair, VerifyOtpError> verify(VerifyOtpCommand command);
}
