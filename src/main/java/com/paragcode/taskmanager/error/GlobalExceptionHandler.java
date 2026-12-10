package com.paragcode.taskmanager.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;

@RestControllerAdvice
public class GlobalExceptionHandler {
	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ResponseEntity<ApiErrorResponse> handleValidation(MethodArgumentNotValidException ex) {
		Map<String, String>  fieldErrors = new LinkedHashMap<>();
		for (FieldError fieldError : ex.getBindingResult().getFieldErrors()) {
			// Keep the first message per field if multiple constraints fail on the same field
			fieldErrors.putIfAbsent(fieldError.getField(), fieldError.getDefaultMessage());
		}

		ApiErrorResponse body = ApiErrorResponse.validationError(
				"One or more fields failed validation",
				fieldErrors
		);

		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	public ResponseEntity<ApiErrorResponse> handleUnreadableJson(HttpMessageNotReadableException ex) {
		ApiErrorResponse body = ApiErrorResponse.of(
				HttpStatus.BAD_REQUEST.value(),
				"Malformed Request",
				"Request body is missing or contains invalid JSON/types"
		);
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
	}

	@ExceptionHandler(NoSuchElementException.class)
	public ResponseEntity<ApiErrorResponse> handleNotFound(NoSuchElementException ex) {
		String message = ex.getMessage() != null ? ex.getMessage() : "Requested resource not found";
		ApiErrorResponse body = ApiErrorResponse.of(
				HttpStatus.NOT_FOUND.value(),
				"Not Found",
				message
		);
		return ResponseEntity.status(HttpStatus.NOT_FOUND).body(body);
	}

	@ExceptionHandler(IllegalArgumentException.class)
	public ResponseEntity<ApiErrorResponse> handleIllegalException(IllegalArgumentException ex) {
		String message = ex.getMessage() != null ? ex.getMessage() : "Bad Request";
		ApiErrorResponse body = ApiErrorResponse.of(
				HttpStatus.BAD_REQUEST.value(),
				"Bad Request",
				message
		);
		return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(body);
	}

	@ExceptionHandler(DuplicateRegistrationNumberException.class)
	public ResponseEntity<ApiErrorResponse> handleDuplicateRegistrationNumberException(DuplicateRegistrationNumberException ex) {
		String message = ex.getMessage() != null ? ex.getMessage() : "Duplicate Registration Number";
		ApiErrorResponse body = ApiErrorResponse.of(
				HttpStatus.CONFLICT.value(),
				"Registration number already present",
				message
		);
		return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
	}

	@ExceptionHandler(InvalidStatusException.class)
	public ResponseEntity<ApiErrorResponse> handleInvalidTransitionException(InvalidStatusException ex) {
		String message = ex.getMessage() != null ? ex.getMessage() : "Invalid Shipment status";
		ApiErrorResponse body = ApiErrorResponse.of(
				HttpStatus.CONFLICT.value(),
				"Invalid Shipment status",
				message
		);
		return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
	}

	@ExceptionHandler(NoSuitableVehicleException.class)
	public ResponseEntity<ApiErrorResponse> handleNoSuitableVehicle(NoSuitableVehicleException ex) {
		ApiErrorResponse body = ApiErrorResponse.of(
				HttpStatus.CONFLICT.value(),
				"No Suitable Vehicle",
				ex.getMessage()
		);
		return ResponseEntity.status(HttpStatus.CONFLICT).body(body);
	}
}
