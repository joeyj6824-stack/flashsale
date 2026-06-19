package com.flashsale.auth.infrastructure.adapter.in.web;

import com.flashsale.auth.application.dto.IncrementBalanceCommand;
import com.flashsale.auth.application.port.in.IncrementBalanceUseCase;
import com.flashsale.auth.infrastructure.adapter.in.web.request.IncrementBalanceRequest;
import com.flashsale.auth.infrastructure.adapter.in.web.response.ApiResponse;
import com.flashsale.auth.infrastructure.adapter.in.web.response.BalanceResponse;
import com.flashsale.auth.infrastructure.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/auth/internal")
@SecurityRequirement(name = OpenApiConfig.INTERNAL_API_KEY)
public class InternalBalanceController extends BaseController {

    private final IncrementBalanceUseCase incrementBalanceUseCase;

    public InternalBalanceController(
            ApiResponseBuilder apiResponseBuilder,
            IncrementBalanceUseCase incrementBalanceUseCase) {
        super(apiResponseBuilder);
        this.incrementBalanceUseCase = incrementBalanceUseCase;
    }

    @PostMapping("/balance/increment")
    public ResponseEntity<ApiResponse> increment(@RequestBody IncrementBalanceRequest request) {
        var result = incrementBalanceUseCase.increment(
                new IncrementBalanceCommand(request.userId(), request.amount(), request.currency()));
        if (!result.isSuccess()) {
            return switch (result.error()) {
                case INVALID_USER_ID, INVALID_AMOUNT -> badRequest(result.error());
                case USER_NOT_FOUND -> notFound(result.error());
                case USER_NOT_VERIFIED -> conflict(result.error());
            };
        }
        var view = result.value();
        return ok(new BalanceResponse(view.userId(), view.balance(), view.currency()));
    }
}
