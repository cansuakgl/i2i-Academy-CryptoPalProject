package com.nomisma.demo.trading;

import com.nomisma.demo.trading.application.TradeProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(TradeProperties.class)
public class TradingConfiguration {
}
