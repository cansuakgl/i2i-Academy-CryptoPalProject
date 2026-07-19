package com.nomisma.demo.common.api;

import com.nomisma.demo.auth.application.AuthenticationException;
import com.nomisma.demo.auth.application.EmailAlreadyRegisteredException;
import com.nomisma.demo.auth.application.MissingAuthenticationException;
import com.nomisma.demo.assets.application.AssetRefreshException;
import com.nomisma.demo.trading.application.AssetPriceUnavailableException;
import com.nomisma.demo.trading.application.InsufficientFundsException;
import com.nomisma.demo.trading.application.InvalidTradeQuoteException;
import com.nomisma.demo.trading.application.TradeQuoteNotFoundException;
import com.nomisma.demo.trading.application.UnsupportedTradeAssetException;
import com.nomisma.demo.llm.application.ChatSessionNotFoundException;
import com.nomisma.demo.llm.application.InvalidChatMessageException;
import com.nomisma.demo.llm.application.LlmResponseParseException;
import com.nomisma.demo.llm.application.LlmUnavailableException;
import jakarta.validation.ConstraintViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(EmailAlreadyRegisteredException.class)
	public ResponseEntity<ApiErrorResponse> handleEmailAlreadyRegistered(EmailAlreadyRegisteredException exception) {
		return ResponseEntity
			.status(HttpStatus.CONFLICT)
			.body(new ApiErrorResponse("EMAIL_ALREADY_REGISTERED", exception.getMessage()));
	}

	@ExceptionHandler(AuthenticationException.class)
	public ResponseEntity<ApiErrorResponse> handleAuthentication(AuthenticationException exception) {
		return ResponseEntity
			.status(HttpStatus.UNAUTHORIZED)
			.body(new ApiErrorResponse("INVALID_CREDENTIALS", exception.getMessage()));
	}

	@ExceptionHandler(MissingAuthenticationException.class)
	public ResponseEntity<ApiErrorResponse> handleMissingAuthentication(MissingAuthenticationException exception) {
		return ResponseEntity
			.status(HttpStatus.UNAUTHORIZED)
			.body(new ApiErrorResponse("UNAUTHORIZED", exception.getMessage()));
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException exception) {
		String message = exception.getBindingResult().getFieldErrors().stream()
			.findFirst()
			.map(error -> error.getField() + " " + error.getDefaultMessage())
			.orElse("Validation failed.");

		return ResponseEntity
			.badRequest()
			.body(new ApiErrorResponse("VALIDATION_ERROR", message));
	}

	@ExceptionHandler(ConstraintViolationException.class)
	public ResponseEntity<ApiErrorResponse> handleConstraintViolation(ConstraintViolationException exception) {
		return ResponseEntity
			.badRequest()
			.body(new ApiErrorResponse("VALIDATION_ERROR", exception.getMessage()));
	}

	@ExceptionHandler(UnsupportedTradeAssetException.class)
	public ResponseEntity<ApiErrorResponse> handleUnsupportedTradeAsset(UnsupportedTradeAssetException exception) {
		return ResponseEntity
			.badRequest()
			.body(new ApiErrorResponse("UNSUPPORTED_TRADE_ASSET", exception.getMessage()));
	}

	@ExceptionHandler(AssetPriceUnavailableException.class)
	public ResponseEntity<ApiErrorResponse> handleAssetPriceUnavailable(AssetPriceUnavailableException exception) {
		return ResponseEntity
			.status(HttpStatus.SERVICE_UNAVAILABLE)
			.body(new ApiErrorResponse("ASSET_PRICE_UNAVAILABLE", exception.getMessage()));
	}

	@ExceptionHandler(InvalidTradeQuoteException.class)
	public ResponseEntity<ApiErrorResponse> handleInvalidTradeQuote(InvalidTradeQuoteException exception) {
		return ResponseEntity
			.badRequest()
			.body(new ApiErrorResponse("INVALID_TRADE_QUOTE", exception.getMessage()));
	}

	@ExceptionHandler(TradeQuoteNotFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleTradeQuoteNotFound(TradeQuoteNotFoundException exception) {
		return ResponseEntity
			.status(HttpStatus.CONFLICT)
			.body(new ApiErrorResponse("TRADE_QUOTE_NOT_FOUND", exception.getMessage()));
	}

	@ExceptionHandler(InsufficientFundsException.class)
	public ResponseEntity<ApiErrorResponse> handleInsufficientFunds(InsufficientFundsException exception) {
		return ResponseEntity
			.status(HttpStatus.CONFLICT)
			.body(new ApiErrorResponse("INSUFFICIENT_FUNDS", exception.getMessage()));
	}

	@ExceptionHandler(AssetRefreshException.class)
	public ResponseEntity<ApiErrorResponse> handleAssetRefresh(AssetRefreshException exception) {
		return ResponseEntity
			.status(HttpStatus.SERVICE_UNAVAILABLE)
			.body(new ApiErrorResponse("ASSET_REFRESH_FAILED", exception.getMessage()));
	}

	@ExceptionHandler(ChatSessionNotFoundException.class)
	public ResponseEntity<ApiErrorResponse> handleChatSessionNotFound(ChatSessionNotFoundException exception) {
		return ResponseEntity
			.status(HttpStatus.NOT_FOUND)
			.body(new ApiErrorResponse("CHAT_SESSION_NOT_FOUND", exception.getMessage()));
	}

	@ExceptionHandler(InvalidChatMessageException.class)
	public ResponseEntity<ApiErrorResponse> handleInvalidChatMessage(InvalidChatMessageException exception) {
		return ResponseEntity
			.badRequest()
			.body(new ApiErrorResponse("INVALID_CHAT_MESSAGE", exception.getMessage()));
	}

	@ExceptionHandler(LlmUnavailableException.class)
	public ResponseEntity<ApiErrorResponse> handleLlmUnavailable(LlmUnavailableException exception) {
		return ResponseEntity
			.status(HttpStatus.SERVICE_UNAVAILABLE)
			.body(new ApiErrorResponse("LLM_UNAVAILABLE", "AI insights are temporarily unavailable. Please try again shortly."));
	}

	@ExceptionHandler(LlmResponseParseException.class)
	public ResponseEntity<ApiErrorResponse> handleLlmResponseParse(LlmResponseParseException exception) {
		return ResponseEntity
			.status(HttpStatus.BAD_GATEWAY)
			.body(new ApiErrorResponse("LLM_RESPONSE_INVALID", "AI insights are temporarily unavailable. Please try again shortly."));
	}
}
