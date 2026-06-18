package com.flashsale.flashsale.application.port.in;

import com.flashsale.application.common.Result;
import com.flashsale.flashsale.application.dto.PurchaseCommand;
import com.flashsale.flashsale.application.dto.PurchaseResult;
import com.flashsale.flashsale.application.error.PurchaseError;

public interface PurchaseFlashSaleUseCase {

    Result<PurchaseResult, PurchaseError> purchase(PurchaseCommand command);
}
