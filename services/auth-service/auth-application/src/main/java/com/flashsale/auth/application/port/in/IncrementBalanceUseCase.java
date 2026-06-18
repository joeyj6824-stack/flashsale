package com.flashsale.auth.application.port.in;

import com.flashsale.application.common.Result;
import com.flashsale.auth.application.dto.BalanceView;
import com.flashsale.auth.application.dto.IncrementBalanceCommand;
import com.flashsale.auth.application.error.IncrementBalanceError;

public interface IncrementBalanceUseCase {

    Result<BalanceView, IncrementBalanceError> increment(IncrementBalanceCommand command);
}
