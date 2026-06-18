package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.application.common.Result;
import com.flashsale.auth.application.dto.BalanceView;
import com.flashsale.auth.application.dto.IncrementBalanceCommand;
import com.flashsale.auth.application.error.IncrementBalanceError;
import com.flashsale.auth.application.port.in.IncrementBalanceUseCase;
import com.flashsale.auth.application.service.BalanceApplicationService;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class TransactionalIncrementBalanceUseCase implements IncrementBalanceUseCase {

    private final BalanceApplicationService balanceApplicationService;

    public TransactionalIncrementBalanceUseCase(BalanceApplicationService balanceApplicationService) {
        this.balanceApplicationService = balanceApplicationService;
    }

    @Override
    @Transactional
    public Result<BalanceView, IncrementBalanceError> increment(IncrementBalanceCommand command) {
        return balanceApplicationService.increment(command);
    }
}
