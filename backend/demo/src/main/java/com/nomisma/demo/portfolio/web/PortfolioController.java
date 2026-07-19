package com.nomisma.demo.portfolio.web;

import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.auth.web.CurrentAuthenticatedUser;
import com.nomisma.demo.portfolio.application.PortfolioService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/portfolio")
@Tag(name = "Portfolio")
public class PortfolioController {

	private final PortfolioService portfolioService;

	public PortfolioController(PortfolioService portfolioService) {
		this.portfolioService = portfolioService;
	}

	@GetMapping("/summary")
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "Return a USD-valued portfolio summary for the authenticated user.")
	@ApiResponse(responseCode = "200", description = "Portfolio summary returned.")
	public PortfolioSummaryResponse summary(@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser) {
		return portfolioService.getSummary(authenticatedUser);
	}

	@GetMapping("/wallets")
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "Return all wallet balances for the authenticated user.")
	@ApiResponse(responseCode = "200", description = "Wallet balances returned.")
	public List<PortfolioWalletResponse> wallets(@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser) {
		return portfolioService.getWallets(authenticatedUser);
	}
}
