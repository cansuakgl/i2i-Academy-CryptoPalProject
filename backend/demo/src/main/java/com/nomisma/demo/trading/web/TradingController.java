package com.nomisma.demo.trading.web;

import com.nomisma.demo.auth.domain.AuthenticatedUser;
import com.nomisma.demo.auth.web.CurrentAuthenticatedUser;
import com.nomisma.demo.common.api.ApiErrorResponse;
import com.nomisma.demo.trading.application.TradeService;
import com.nomisma.demo.trading.domain.ExecutedTrade;
import com.nomisma.demo.trading.domain.TradeHistoryItem;
import com.nomisma.demo.trading.domain.TradeQuote;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/trades")
@Tag(name = "Trading")
public class TradingController {

	private final TradeService tradeService;

	public TradingController(TradeService tradeService) {
		this.tradeService = tradeService;
	}

	@PostMapping("/quotes")
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "Create a 15-second USD-quoted trade quote for the authenticated user.")
	@ApiResponse(responseCode = "200", description = "Quote created.")
	@ApiResponse(
		responseCode = "400",
		description = "Quote request invalid.",
		content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
	)
	public CreateTradeQuoteResponse createQuote(
		@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser,
		@Valid @RequestBody CreateTradeQuoteRequest request
	) {
		TradeQuote quote = tradeService.createQuote(authenticatedUser, request);
		return new CreateTradeQuoteResponse(
			quote.quoteId(),
			quote.side(),
			quote.assetSymbol(),
			quote.quoteAssetSymbol(),
			quote.amountType(),
			quote.requestedAmount(),
			quote.assetQuantity(),
			quote.quoteAmount(),
			quote.executionPrice(),
			quote.createdAt(),
			quote.expiresAt()
		);
	}

	@PostMapping("/execute")
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "Execute a previously issued trade quote if it is still valid.")
	@ApiResponse(responseCode = "200", description = "Trade executed.")
	@ApiResponse(
		responseCode = "409",
		description = "Quote expired or balance insufficient.",
		content = @Content(schema = @Schema(implementation = ApiErrorResponse.class))
	)
	public ExecuteTradeResponse executeQuote(
		@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser,
		@Valid @RequestBody ExecuteTradeRequest request
	) {
		ExecutedTrade trade = tradeService.executeQuote(authenticatedUser, request.quoteId());
		return new ExecuteTradeResponse(
			trade.tradeId(),
			trade.quote().quoteId(),
			trade.quote().side(),
			trade.quote().assetSymbol(),
			trade.quote().quoteAssetSymbol(),
			trade.quote().amountType(),
			trade.quote().requestedAmount(),
			trade.quote().assetQuantity(),
			trade.quote().quoteAmount(),
			trade.quote().executionPrice(),
			trade.executedAt()
		);
	}

	@GetMapping("/history")
	@SecurityRequirement(name = "sessionCookieAuth")
	@Operation(summary = "Return recent trades for the authenticated user.")
	@ApiResponse(responseCode = "200", description = "Trade history returned.")
	public List<TradeHistoryItemResponse> history(
		@CurrentAuthenticatedUser AuthenticatedUser authenticatedUser,
		@RequestParam(defaultValue = "20") int limit
	) {
		List<TradeHistoryItem> trades = tradeService.getTradeHistory(authenticatedUser, limit);
		return trades.stream()
			.map(trade -> new TradeHistoryItemResponse(
				trade.tradeId(),
				trade.side(),
				trade.assetSymbol(),
				trade.quoteAssetSymbol(),
				trade.quantity(),
				trade.executionPrice(),
				trade.grossAmount(),
				trade.executedAt()
			))
			.toList();
	}
}
