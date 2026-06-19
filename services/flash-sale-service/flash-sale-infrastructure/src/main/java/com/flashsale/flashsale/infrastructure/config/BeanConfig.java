package com.flashsale.flashsale.infrastructure.config;

import com.flashsale.flashsale.application.port.in.GetCurrentFlashSaleUseCase;
import com.flashsale.flashsale.application.port.in.GetOrderStatusUseCase;
import com.flashsale.flashsale.application.port.in.PurchaseFlashSaleUseCase;
import com.flashsale.flashsale.application.port.out.FlashSaleConfigPort;
import com.flashsale.flashsale.application.port.out.OrderQueryPort;
import com.flashsale.flashsale.application.port.out.PurchaseRepositoryPort;
import com.flashsale.flashsale.application.port.out.StockQueryPort;
import com.flashsale.flashsale.application.port.out.StockReservePort;
import com.flashsale.flashsale.application.service.FlashSaleApplicationService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties({FlashSaleApiProperties.class, OutboxProperties.class, FlashSaleQuotaProperties.class})
public class BeanConfig {

    @Bean
    public FlashSaleApplicationService flashSaleApplicationService(
            FlashSaleConfigPort flashSaleConfigPort,
            StockQueryPort stockQueryPort,
            StockReservePort stockReservePort,
            PurchaseRepositoryPort purchaseRepositoryPort,
            OrderQueryPort orderQueryPort) {
        return new FlashSaleApplicationService(
                flashSaleConfigPort,
                stockQueryPort,
                stockReservePort,
                purchaseRepositoryPort,
                orderQueryPort);
    }

    @Bean
    public GetCurrentFlashSaleUseCase getCurrentFlashSaleUseCase(FlashSaleApplicationService service) {
        return service;
    }

    @Bean
    public PurchaseFlashSaleUseCase purchaseFlashSaleUseCase(FlashSaleApplicationService service) {
        return service;
    }

    @Bean
    public GetOrderStatusUseCase getOrderStatusUseCase(FlashSaleApplicationService service) {
        return service;
    }
}
