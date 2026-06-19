package com.flashsale.flashsale.infrastructure.adapter.in.web;

import com.flashsale.flashsale.application.dto.CurrentProductView;
import com.flashsale.flashsale.application.dto.PurchaseCommand;
import com.flashsale.flashsale.application.port.in.GetCurrentFlashSaleUseCase;
import com.flashsale.flashsale.application.port.in.GetOrderStatusUseCase;
import com.flashsale.flashsale.application.port.in.PurchaseFlashSaleUseCase;
import com.flashsale.flashsale.domain.model.OrderId;
import com.flashsale.flashsale.domain.model.ProductId;
import com.flashsale.domain.model.UserId;
import com.flashsale.flashsale.infrastructure.adapter.in.web.request.PurchaseRequest;
import com.flashsale.flashsale.infrastructure.adapter.in.web.response.ApiResponse;
import com.flashsale.flashsale.infrastructure.adapter.in.web.response.CurrentProductResponse;
import com.flashsale.flashsale.infrastructure.adapter.in.web.response.OrderStatusResponse;
import com.flashsale.flashsale.infrastructure.adapter.in.web.response.PurchaseResponse;
import com.flashsale.flashsale.infrastructure.adapter.in.web.security.JwtAuthentication;
import com.flashsale.flashsale.infrastructure.config.OpenApiConfig;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/flashsale")
public class FlashSaleController extends BaseController {

    private final GetCurrentFlashSaleUseCase getCurrentFlashSaleUseCase;
    private final PurchaseFlashSaleUseCase purchaseFlashSaleUseCase;
    private final GetOrderStatusUseCase getOrderStatusUseCase;

    public FlashSaleController(
            ApiResponseBuilder apiResponseBuilder,
            GetCurrentFlashSaleUseCase getCurrentFlashSaleUseCase,
            PurchaseFlashSaleUseCase purchaseFlashSaleUseCase,
            GetOrderStatusUseCase getOrderStatusUseCase) {
        super(apiResponseBuilder);
        this.getCurrentFlashSaleUseCase = getCurrentFlashSaleUseCase;
        this.purchaseFlashSaleUseCase = purchaseFlashSaleUseCase;
        this.getOrderStatusUseCase = getOrderStatusUseCase;
    }

    @GetMapping("/current")
    public ResponseEntity<ApiResponse> current() {
        var result = getCurrentFlashSaleUseCase.getCurrent();
        if (!result.isSuccess()) {
            return conflict(result.error());
        }
        List<CurrentProductResponse> products = result.value().stream()
                .map(this::toResponse)
                .toList();
        return ok(products);
    }

    @PostMapping("/purchase")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public ResponseEntity<ApiResponse> purchase(Authentication authentication, @RequestBody PurchaseRequest request) {
        UserId userId = ((JwtAuthentication) authentication).getPrincipal();
        var result = purchaseFlashSaleUseCase.purchase(
                new PurchaseCommand(userId, ProductId.of(request.productId())));
        if (!result.isSuccess()) {
            return switch (result.error()) {
                case RESERVE_UNAVAILABLE -> serviceUnavailable(result.error());
                default -> conflict(result.error());
            };
        }
        var purchase = result.value();
        return ok(new PurchaseResponse(purchase.orderId().value(), purchase.status()));
    }

    @GetMapping("/orders/{orderId}")
    @SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
    public ResponseEntity<ApiResponse> orderStatus(Authentication authentication, @PathVariable UUID orderId) {
        UserId userId = ((JwtAuthentication) authentication).getPrincipal();
        var result = getOrderStatusUseCase.getOrderStatus(userId, new OrderId(orderId));
        if (!result.isSuccess()) {
            return notFound(result.error());
        }
        var order = result.value();
        return ok(new OrderStatusResponse(
                order.orderId().value(),
                order.productId().value(),
                order.status(),
                order.totalAmount(),
                order.createdAt()));
    }

    private CurrentProductResponse toResponse(CurrentProductView product) {
        return new CurrentProductResponse(
                product.productId().value(),
                product.name(),
                product.price(),
                product.quantityAvailable());
    }
}
