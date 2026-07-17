package com.nomisma.demo.common.api;

import com.nomisma.demo.auth.application.AuthenticationException;
import com.nomisma.demo.auth.application.EmailAlreadyRegisteredException;
import com.nomisma.demo.auth.application.MissingAuthenticationException;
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
}
