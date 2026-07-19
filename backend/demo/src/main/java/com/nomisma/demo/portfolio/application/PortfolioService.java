package com.nomisma.demo.portfolio.application;

import com.nomisma.demo.assets.UsdAssetPricingService;
import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.portfolio.web.PortfolioSummaryResponse;
import com.nomisma.demo.portfolio.web.PortfolioWalletResponse;
import com.nomisma.demo.trading.domain.WalletSnapshot;
import com.nomisma.demo.trading.infrastructure.TradingRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class PortfolioService {

	private final TradingRepository tradingRepository;
	private final UsdAssetPricingService usdAssetPricingService;

	public PortfolioService(
		TradingRepository tradingRepository,
		UsdAssetPricingService usdAssetPricingService
	) {
		this.tradingRepository = tradingRepository;
		this.usdAssetPricingService = usdAssetPricingService;
	}

	public PortfolioSummaryResponse getSummary(AuthenticatedUser authenticatedUser) {
		List<PortfolioWalletResponse> wallets = getWallets(authenticatedUser);
		BigDecimal totalEstimatedValueUsd = wallets.stream()
			.map(wallet -> wallet.estimatedValueUsd() == null ? BigDecimal.ZERO : wallet.estimatedValueUsd())
			.reduce(BigDecimal.ZERO, BigDecimal::add);

		BigDecimal availableUsdBalance = wallets.stream()
			.filter(wallet -> "USD".equals(wallet.assetSymbol()))
			.findFirst()
			.map(PortfolioWalletResponse::availableBalance)
			.orElse(BigDecimal.ZERO);

		return new PortfolioSummaryResponse(
			availableUsdBalance,
			totalEstimatedValueUsd.stripTrailingZeros(),
			wallets.size()
		);
	}

	public List<PortfolioWalletResponse> getWallets(AuthenticatedUser authenticatedUser) {
		return tradingRepository.findWalletsByUserId(authenticatedUser.userId()).stream()
			.map(this::toResponse)
			.toList();
	}

	private PortfolioWalletResponse toResponse(WalletSnapshot wallet) {
		BigDecimal totalBalance = wallet.availableBalance().add(wallet.lockedBalance());
		BigDecimal priceUsd = usdAssetPricingService.findPriceUsd(wallet.assetSymbol()).orElse(null);
		BigDecimal estimatedValueUsd = priceUsd == null ? null : totalBalance.multiply(priceUsd).stripTrailingZeros();

		return new PortfolioWalletResponse(
			wallet.assetSymbol(),
			wallet.assetName(),
			wallet.assetType(),
			wallet.availableBalance().stripTrailingZeros(),
			wallet.lockedBalance().stripTrailingZeros(),
			totalBalance.stripTrailingZeros(),
			priceUsd == null ? null : priceUsd.stripTrailingZeros(),
			estimatedValueUsd
		);
	}
}
