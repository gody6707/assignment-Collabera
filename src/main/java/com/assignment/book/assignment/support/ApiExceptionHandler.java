package com.assignment.book.assignment.support;

import java.net.URI;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;

@RestControllerAdvice
public class ApiExceptionHandler {

	@ExceptionHandler(ResourceNotFoundException.class)
	public ProblemDetail handleNotFound(ResourceNotFoundException exception, WebRequest request) {
		return problem(HttpStatus.NOT_FOUND, exception.getMessage(), request);
	}

	@ExceptionHandler(ConflictException.class)
	public ProblemDetail handleConflict(ConflictException exception, WebRequest request) {
		return problem(HttpStatus.CONFLICT, exception.getMessage(), request);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public ProblemDetail handleValidation(MethodArgumentNotValidException exception, WebRequest request) {
		ProblemDetail problemDetail = problem(HttpStatus.BAD_REQUEST, "Request validation failed", request);
		Map<String, String> validationErrors = new LinkedHashMap<>();
		for (FieldError fieldError : exception.getBindingResult().getFieldErrors()) {
			validationErrors.put(fieldError.getField(), fieldError.getDefaultMessage());
		}
		problemDetail.setProperty("validationErrors", validationErrors);
		return problemDetail;
	}

	private ProblemDetail problem(HttpStatus status, String message, WebRequest request) {
		ProblemDetail problemDetail = ProblemDetail.forStatusAndDetail(status, message);
		problemDetail.setTitle(status.getReasonPhrase());
		problemDetail.setProperty("timestamp", OffsetDateTime.now());
		if (request instanceof ServletWebRequest servletWebRequest) {
			problemDetail.setInstance(URI.create(servletWebRequest.getRequest().getRequestURI()));
		}
		return problemDetail;
	}
}
