package com.nomisma.demo.trading.application;

import java.time.Duration;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "nomisma.trading")
public record TradeProperties(Duration quoteTtl, String quoteKeyPrefix) {
}
