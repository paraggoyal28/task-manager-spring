package com.paragcode.taskmanager.error;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record ApiErrorResponse (
	int status,
	String error,
	String message,
	Instant timestamp,
	Map<String, String> errors
) {
	public static ApiErrorResponse of(int status, String error, String message) {
		return new ApiErrorResponse(status, error, message, Instant.now(), null);
	}

	public static ApiErrorResponse validationError(String message, Map<String, String> fieldErrors) {
		return  new ApiErrorResponse(400, "Validation Failed", message, Instant.now(), fieldErrors);
	}
}
