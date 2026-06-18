package com.flashsale.flashsale.infrastructure.config;

import com.flashsale.flashsale.application.port.in.GetCurrentFlashSaleUseCase;
import com.flashsale.flashsale.application.port.in.PurchaseFlashSaleUseCase;
import com.flashsale.flashsale.application.port.out.FlashSaleConfigPort;
import com.flashsale.flashsale.application.port.out.OrderRepositoryPort;
import com.flashsale.flashsale.application.port.out.PurchaseEventPort;
import com.flashsale.flashsale.application.port.out.StockQueryPort;
import com.flashsale.flashsale.application.port.out.StockReservePort;
import com.flashsale.flashsale.application.service.FlashSaleApplicationService;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(FlashSaleApiProperties.class)
public class BeanConfig {

    @Bean
    public FlashSaleApplicationService flashSaleApplicationService(
            FlashSaleConfigPort flashSaleConfigPort,
            StockQueryPort stockQueryPort,
            StockReservePort stockReservePort,
            OrderRepositoryPort orderRepositoryPort,
            PurchaseEventPort purchaseEventPort) {
        return new FlashSaleApplicationService(
                flashSaleConfigPort,
                stockQueryPort,
                stockReservePort,
                orderRepositoryPort,
                purchaseEventPort);
    }

    @Bean
    public GetCurrentFlashSaleUseCase getCurrentFlashSaleUseCase(FlashSaleApplicationService service) {
        return service;
    }

    @Bean
    public PurchaseFlashSaleUseCase purchaseFlashSaleUseCase(FlashSaleApplicationService service) {
        return service;
    }
}
