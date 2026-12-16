package com.krushimitra.exception;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Global exception handler returning structured JSON for /api/** routes
 * and user-friendly error pages for Thymeleaf routes.
 */
@ControllerAdvice
public class GlobalExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

	@ExceptionHandler(ResourceNotFoundException.class)
	public Object handleNotFound(ResourceNotFoundException ex, HttpServletRequest request) {
		return buildResponse(HttpStatus.NOT_FOUND, ex.getMessage(), null, request);
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public Object handleStaticResourceNotFound(NoResourceFoundException ex, HttpServletRequest request) {
		return buildResponse(HttpStatus.NOT_FOUND, "The requested resource was not found.", null, request);
	}

	@ExceptionHandler(BusinessValidationException.class)
	public Object handleBusinessValidation(BusinessValidationException ex, HttpServletRequest request) {
		return buildResponse(HttpStatus.BAD_REQUEST, ex.getMessage(), null, request);
	}

	@ExceptionHandler(ExternalApiException.class)
	public Object handleExternalApi(ExternalApiException ex, HttpServletRequest request) {
		log.warn("External integration failure on {} [{}]: HTTP {} ({})",
				request.getRequestURI(), ex.getProviderCode(), ex.getStatusCode(), ex.getCategory());
		HttpStatus mappedStatus = switch (ex.getCategory()) {
			case RATE_LIMITED -> HttpStatus.TOO_MANY_REQUESTS;
			case TIMEOUT -> HttpStatus.GATEWAY_TIMEOUT;
			default -> HttpStatus.BAD_GATEWAY;
		};
		return buildResponse(mappedStatus, ex.getUserMessage(), null, request);
	}

	@ExceptionHandler(AuthenticationException.class)
	public Object handleAuthenticationFailure(AuthenticationException ex, HttpServletRequest request) {
		log.warn("Authentication failed on {}: {}", request.getRequestURI(), ex.getClass().getSimpleName());
		return buildResponse(HttpStatus.UNAUTHORIZED, "Invalid credentials.", null, request);
	}

	@ExceptionHandler({ UnauthorizedAccessException.class, TenantIsolationException.class, AccessDeniedException.class })
	public Object handleForbidden(RuntimeException ex, HttpServletRequest request) {
		log.warn("Access denied on {}: {}", request.getRequestURI(), ex.getMessage());
		return buildResponse(HttpStatus.FORBIDDEN, "You do not have permission to perform this action.", null, request);
	}

	@ExceptionHandler(MethodArgumentNotValidException.class)
	public Object handleValidation(MethodArgumentNotValidException ex, HttpServletRequest request) {
		Map<String, String> fieldErrors = new LinkedHashMap<>();
		for (FieldError error : ex.getBindingResult().getFieldErrors()) {
			fieldErrors.putIfAbsent(error.getField(), error.getDefaultMessage());
		}
		return buildResponse(HttpStatus.BAD_REQUEST, "Validation failed. Please check the submitted fields.",
				fieldErrors, request);
	}

	@ExceptionHandler(Exception.class)
	public Object handleUnexpected(Exception ex, HttpServletRequest request) {
		log.error("Unhandled error on {}", request.getRequestURI(), ex);
		return buildResponse(HttpStatus.INTERNAL_SERVER_ERROR,
				"An unexpected error occurred. Please try again shortly.", null, request);
	}

	private Object buildResponse(HttpStatus status, String message, Map<String, String> fieldErrors,
			HttpServletRequest request) {
		if (isApiRequest(request)) {
			ApiErrorResponse body = new ApiErrorResponse(
					status.value(),
					status.getReasonPhrase(),
					message,
					request.getRequestURI(),
					Instant.now(),
					fieldErrors
			);
			return ResponseEntity.status(status).body(body);
		}
		ModelAndView mav = new ModelAndView("error/error");
		mav.setStatus(status);
		mav.addObject("statusCode", status.value());
		mav.addObject("errorTitle", status.getReasonPhrase());
		mav.addObject("errorMessage", message);
		return mav;
	}

	private boolean isApiRequest(HttpServletRequest request) {
		String uri = request.getRequestURI();
		String accept = request.getHeader("Accept");
		return (uri != null && uri.startsWith("/api/"))
				|| (accept != null && accept.contains("application/json"));
	}
}
