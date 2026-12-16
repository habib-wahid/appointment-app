package com.salon.appointment_api.shared.web;

import java.util.ArrayList;
import java.util.List;

import com.salon.appointment_api.shared.ApiException;
import com.salon.appointment_api.shared.BusinessRuleViolationException;
import com.salon.appointment_api.shared.ProblemProperties;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import org.springframework.context.MessageSourceResolvable;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every API error into an RFC 9457 {@code ProblemDetail}:
 * <ul>
 * <li>{@link BusinessRuleViolationException} → 409/422 with {@code rule} and extra properties</li>
 * <li>{@link ApiException} → its status with {@code code}</li>
 * <li>bean validation failures → 400 with {@code code: VALIDATION_FAILED} and {@code errors[]}</li>
 * <li>Spring MVC errors (404, 405, unreadable body …) → their status with a {@code code}</li>
 * <li>anything else → 500 with {@code code: INTERNAL_ERROR}, no internals leaked</li>
 * </ul>
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Logger log = LoggerFactory.getLogger(ApiExceptionHandler.class);

	public record FieldErrorItem(String field, String message) {
	}

	@ExceptionHandler(BusinessRuleViolationException.class)
	ResponseEntity<ProblemDetail> handleRuleViolation(BusinessRuleViolationException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.status(), ex.getMessage());
		problem.setTitle(ex.status().getReasonPhrase());
		problem.setProperty(ProblemProperties.RULE, ex.rule());
		ex.properties().forEach(problem::setProperty);
		return ResponseEntity.status(ex.status()).body(problem);
	}

	@ExceptionHandler(ApiException.class)
	ResponseEntity<ProblemDetail> handleApiException(ApiException ex) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(ex.status(), ex.getMessage());
		problem.setTitle(ex.status().getReasonPhrase());
		problem.setProperty(ProblemProperties.CODE, ex.code());
		ex.properties().forEach(problem::setProperty);
		return ResponseEntity.status(ex.status()).body(problem);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<ProblemDetail> handleUnexpected(Exception ex) {
		log.error("Unhandled exception", ex);
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
				"Something went wrong. Please try again.");
		problem.setProperty(ProblemProperties.CODE, "INTERNAL_ERROR");
		return ResponseEntity.internalServerError().body(problem);
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException ex,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<FieldErrorItem> errors = new ArrayList<>();
		ex.getBindingResult().getFieldErrors()
			.forEach(fe -> errors.add(new FieldErrorItem(fe.getField(), messageOf(fe))));
		ex.getBindingResult().getGlobalErrors()
			.forEach(ge -> errors.add(new FieldErrorItem(ge.getObjectName(), messageOf(ge))));
		return validationProblem(errors, headers);
	}

	@Override
	protected @Nullable ResponseEntity<Object> handleHandlerMethodValidationException(
			HandlerMethodValidationException ex, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		List<FieldErrorItem> errors = new ArrayList<>();
		ex.getParameterValidationResults().forEach(result -> {
			String name = result.getMethodParameter().getParameterName();
			result.getResolvableErrors().forEach(err -> {
				String field = (err instanceof FieldError fe) ? fe.getField() : name;
				errors.add(new FieldErrorItem(field != null ? field : "", messageOf(err)));
			});
		});
		return validationProblem(errors, headers);
	}

	/** Adds a {@code code} to every problem Spring MVC builds itself (404, 405, 415, unreadable body …). */
	@Override
	protected ResponseEntity<Object> createResponseEntity(@Nullable Object body, HttpHeaders headers,
			HttpStatusCode statusCode, WebRequest request) {
		if (body instanceof ProblemDetail problem
				&& (problem.getProperties() == null || !problem.getProperties().containsKey(ProblemProperties.CODE))) {
			problem.setProperty(ProblemProperties.CODE, codeFor(statusCode));
		}
		return super.createResponseEntity(body, headers, statusCode, request);
	}

	private ResponseEntity<Object> validationProblem(List<FieldErrorItem> errors, HttpHeaders headers) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"The request has invalid fields.");
		problem.setTitle(HttpStatus.BAD_REQUEST.getReasonPhrase());
		problem.setProperty(ProblemProperties.CODE, "VALIDATION_FAILED");
		problem.setProperty(ProblemProperties.ERRORS, errors);
		return ResponseEntity.badRequest().headers(headers).body(problem);
	}

	private static String messageOf(MessageSourceResolvable error) {
		return error.getDefaultMessage() != null ? error.getDefaultMessage() : "is invalid";
	}

	private static String codeFor(HttpStatusCode statusCode) {
		HttpStatus status = HttpStatus.resolve(statusCode.value());
		return status != null ? status.name() : "HTTP_" + statusCode.value();
	}

}
