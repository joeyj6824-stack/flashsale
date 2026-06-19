package com.flashsale.flashsale.application.service;

import com.flashsale.application.common.Result;
import com.flashsale.flashsale.application.dto.CreateOrderCommand;
import com.flashsale.flashsale.application.dto.CurrentProductView;
import com.flashsale.flashsale.application.dto.FlashSaleProductView;
import com.flashsale.flashsale.application.dto.FlashSaleSlotView;
import com.flashsale.flashsale.application.dto.OrderCreatedEvent;
import com.flashsale.flashsale.application.dto.OrderStatusView;
import com.flashsale.flashsale.application.dto.PurchaseCommand;
import com.flashsale.flashsale.application.dto.PurchaseResult;
import com.flashsale.flashsale.application.error.PurchaseError;
import com.flashsale.flashsale.application.port.in.GetCurrentFlashSaleUseCase;
import com.flashsale.flashsale.application.port.in.GetOrderStatusUseCase;
import com.flashsale.flashsale.application.port.in.PurchaseFlashSaleUseCase;
import com.flashsale.flashsale.application.port.out.FlashSaleConfigPort;
import com.flashsale.flashsale.application.port.out.OrderQueryPort;
import com.flashsale.flashsale.application.port.out.PurchaseRepositoryPort;
import com.flashsale.flashsale.application.port.out.ReserveOutcome;
import com.flashsale.flashsale.application.port.out.StockQueryPort;
import com.flashsale.flashsale.application.port.out.StockReservePort;
import com.flashsale.flashsale.domain.model.OrderId;
import com.flashsale.flashsale.domain.model.OrderStatus;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import com.flashsale.domain.model.UserId;

import java.util.UUID;

public class FlashSaleApplicationService
        implements GetCurrentFlashSaleUseCase, PurchaseFlashSaleUseCase, GetOrderStatusUseCase {

    private final FlashSaleConfigPort flashSaleConfigPort;
    private final StockQueryPort stockQueryPort;
    private final StockReservePort stockReservePort;
    private final PurchaseRepositoryPort purchaseRepositoryPort;
    private final OrderQueryPort orderQueryPort;

    public FlashSaleApplicationService(
            FlashSaleConfigPort flashSaleConfigPort,
            StockQueryPort stockQueryPort,
            StockReservePort stockReservePort,
            PurchaseRepositoryPort purchaseRepositoryPort,
            OrderQueryPort orderQueryPort) {
        this.flashSaleConfigPort = flashSaleConfigPort;
        this.stockQueryPort = stockQueryPort;
        this.stockReservePort = stockReservePort;
        this.purchaseRepositoryPort = purchaseRepositoryPort;
        this.orderQueryPort = orderQueryPort;
    }

    @Override
    public Result<List<CurrentProductView>, PurchaseError> getCurrent() {
        return flashSaleConfigPort.getActiveSlot()
                .map(this::toCurrentProducts)
                .map(Result::<List<CurrentProductView>, PurchaseError>ok)
                .orElseGet(() -> Result.fail(PurchaseError.NO_ACTIVE_SLOT));
    }

    @Override
    public Result<PurchaseResult, PurchaseError> purchase(PurchaseCommand command) {
        FlashSaleSlotView slot = flashSaleConfigPort.getActiveSlot()
                .orElse(null);
        if (slot == null) {
            return Result.fail(PurchaseError.NO_ACTIVE_SLOT);
        }

        FlashSaleProductView product = slot.products().stream()
                .filter(item -> item.productId().equals(command.productId()))
                .findFirst()
                .orElse(null);
        if (product == null) {
            return Result.fail(PurchaseError.PRODUCT_NOT_IN_SLOT);
        }

        ReserveOutcome outcome = stockReservePort.reserve(
                slot.slotId(),
                product.productId(),
                command.userId(),
                product.priceMinorUnits());

        PurchaseError reserveError = mapReserveError(outcome);
        if (reserveError != null) {
            return Result.fail(reserveError);
        }

        OrderId orderId = OrderId.generate();
        LocalDate orderDate = LocalDate.now(ZoneOffset.UTC);
        OrderCreatedEvent event = new OrderCreatedEvent(
                UUID.randomUUID(),
                orderId.value(),
                product.flashSaleProductId(),
                product.productId().value(),
                command.userId().value(),
                slot.slotId().value(),
                1,
                product.priceMinorUnits(),
                Instant.now());
        try {
            purchaseRepositoryPort.saveOrderAndOutbox(new CreateOrderCommand(
                    orderId,
                    command.userId(),
                    product.flashSaleProductId(),
                    slot.slotId(),
                    product.productId(),
                    product.salePrice(),
                    orderDate), event);
        } catch (RuntimeException exception) {
            stockReservePort.compensate(
                    slot.slotId(),
                    product.productId(),
                    command.userId(),
                    product.priceMinorUnits());
            return Result.fail(PurchaseError.ORDER_PERSIST_FAILED);
        }

        return Result.ok(new PurchaseResult(orderId, OrderStatus.PENDING));
    }

    @Override
    public Result<OrderStatusView, PurchaseError> getOrderStatus(UserId userId, OrderId orderId) {
        return orderQueryPort.findByIdAndUser(orderId, userId)
                .map(Result::<OrderStatusView, PurchaseError>ok)
                .orElseGet(() -> Result.fail(PurchaseError.ORDER_NOT_FOUND));
    }

    private List<CurrentProductView> toCurrentProducts(FlashSaleSlotView slot) {
        List<CurrentProductView> products = new ArrayList<>();
        for (FlashSaleProductView product : slot.products()) {
            int remaining = stockQueryPort.getRemainingQuantity(slot.slotId(), product.productId());
            products.add(new CurrentProductView(
                    product.productId(),
                    product.productName(),
                    product.salePrice(),
                    remaining));
        }
        return products;
    }

    private PurchaseError mapReserveError(ReserveOutcome outcome) {
        return switch (outcome) {
            case SUCCESS -> null;
            case DAILY_QUOTA_EXCEEDED -> PurchaseError.DAILY_QUOTA_EXCEEDED;
            case SOLD_OUT -> PurchaseError.SOLD_OUT;
            case INSUFFICIENT_BALANCE -> PurchaseError.INSUFFICIENT_BALANCE;
            case UNAVAILABLE -> PurchaseError.RESERVE_UNAVAILABLE;
        };
    }
}
