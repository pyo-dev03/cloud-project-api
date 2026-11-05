package com.cloudprojecteam.cloud_project_api.common;

import com.cloudprojecteam.cloud_project_api.common.ApiErrorResponse.InvalidField;
import java.time.Duration;
import java.util.List;
import org.springframework.beans.TypeMismatchException;
import org.springframework.dao.DataAccessResourceFailureException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.transaction.CannotCreateTransactionException;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.ErrorResponseException;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.accept.InvalidApiVersionException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import tools.jackson.core.JacksonException;
import tools.jackson.core.exc.StreamConstraintsException;
import tools.jackson.databind.exc.InvalidFormatException;

/**
 * 프레임워크와 애플리케이션에서 발생한 예외를 API 명세에 정의된 공통 에러 응답 형식으로 변환합니다.
 *
 * <p>명세에 에러 코드가 정의된 예외만 변환하며, 정의되지 않은 상황에서는 프레임워크의 기본 응답을 유지합니다. 임의의
 * 에러 코드를 추가하면 클라이언트가 처리할 수 없는 값이 반환될 수 있기 때문입니다.
 *
 * <p>기반 클래스에서 요청 본문 읽기 실패, 미지원 미디어 타입, 검증 실패 예외를 이미 분류하므로, HTTP 상태 코드만으로
 * 에러 코드를 결정할 수 없는 경우에 한해 해당 처리 메서드를 재정의합니다.
 *
 * <p>입력값 검증 실패는 요청 본문, 요청 파라미터, 경로 변수에서 발생할 수 있으며, 모두 동일한 형식의 실패 필드
 * 목록으로 변환합니다.
 *
 * <p>요청 본문의 필드 값이 유효하지 않은 경우와 본문 자체를 해석할 수 없는 경우를 구분합니다.
 *
 * <p>정의되지 않은 열거값이나 타입이 일치하지 않는 필드 값은 명세에 따라 검증 실패로 처리합니다. 역직렬화
 * 과정에서 확인한 필드 위치를 검증 실패 목록으로 변환하여 반환합니다.
 *
 * <p>본문 자체를 해석할 수 없는 경우에만 요청 형식 오류로 처리합니다.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	private static final Duration DEFAULT_RETRY_AFTER = Duration.ofSeconds(60);

	private static final String UNKNOWN_FIELD = "unknown";

	@ExceptionHandler(ApiException.class)
	ResponseEntity<Object> handleApiException(ApiException exception, WebRequest request) {
		return respond(exception, exception.errorCode(), exception.getMessage(), exception.invalidFields(),
				exception.retryAfter(), request);
	}

	@ExceptionHandler({ DataAccessResourceFailureException.class, CannotCreateTransactionException.class })
	ResponseEntity<Object> handleDataAccessResourceFailure(Exception exception, WebRequest request) {
		return respond(exception, ErrorCode.COMMON_SERVICE_UNAVAILABLE, request);
	}

	@ExceptionHandler(Exception.class)
	ResponseEntity<Object> handleUnexpectedException(Exception exception, WebRequest request) {
		return respond(exception, ErrorCode.COMMON_INTERNAL_SERVER_ERROR, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMediaTypeNotSupported(HttpMediaTypeNotSupportedException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return respond(exception, ErrorCode.COMMON_UNSUPPORTED_MEDIA_TYPE, request);
	}

	@Override
	protected ResponseEntity<Object> handleMaxUploadSizeExceededException(MaxUploadSizeExceededException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return respond(exception, ErrorCode.COMMON_PAYLOAD_TOO_LARGE, request);
	}

	@Override
	protected ResponseEntity<Object> handleHttpMessageNotReadable(HttpMessageNotReadableException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		if (exceedsReadConstraints(exception)) {
			return respond(exception, ErrorCode.COMMON_PAYLOAD_TOO_LARGE, request);
		}
		InvalidFormatException invalidFormat = invalidFormat(exception);
		if (invalidFormat != null) {
			return respondValidationFailed(exception, List.of(invalidField(invalidFormat)), request);
		}
		return respond(exception, ErrorCode.COMMON_BAD_REQUEST, request);
	}

	@Override
	protected ResponseEntity<Object> handleMethodArgumentNotValid(MethodArgumentNotValidException exception,
			HttpHeaders headers, HttpStatusCode status, WebRequest request) {
		return respondValidationFailed(exception, invalidFields(exception.getBindingResult()), request);
	}

	@Override
	protected ResponseEntity<Object> handleHandlerMethodValidationException(
			HandlerMethodValidationException exception, HttpHeaders headers, HttpStatusCode status,
			WebRequest request) {
		return respondValidationFailed(exception, invalidFields(exception), request);
	}

	@Override
	protected ResponseEntity<Object> handleTypeMismatch(TypeMismatchException exception, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		return respondValidationFailed(exception, List.of(invalidField(exception)), request);
	}

	@Override
	protected ResponseEntity<Object> handleErrorResponseException(ErrorResponseException exception, HttpHeaders headers,
			HttpStatusCode status, WebRequest request) {
		if (exception instanceof InvalidApiVersionException) {
			return respond(exception, ErrorCode.COMMON_INVALID_API_VERSION, request);
		}
		return super.handleErrorResponseException(exception, headers, status, request);
	}

	private ResponseEntity<Object> respond(Exception exception, ErrorCode errorCode, WebRequest request) {
		return respond(exception, errorCode, errorCode.defaultMessage(), null, null, request);
	}

	private ResponseEntity<Object> respondValidationFailed(Exception exception, List<InvalidField> fields,
			WebRequest request) {
		ErrorCode errorCode = ErrorCode.COMMON_VALIDATION_FAILED;
		return respond(exception, errorCode, errorCode.defaultMessage(), fields, null, request);
	}

	private ResponseEntity<Object> respond(Exception exception, ErrorCode errorCode, String message,
			List<InvalidField> fields, Duration retryAfter, WebRequest request) {
		HttpHeaders headers = new HttpHeaders();
		if (errorCode.retryAfterRequired()) {
			Duration seconds = retryAfter != null ? retryAfter : DEFAULT_RETRY_AFTER;
			headers.set(HttpHeaders.RETRY_AFTER, String.valueOf(seconds.toSeconds()));
		}
		ApiErrorResponse body = fields != null ? ApiErrorResponse.of(errorCode, message, fields)
				: ApiErrorResponse.of(errorCode, message);
		logIfServerError(exception, errorCode);
		return handleExceptionInternal(exception, body, headers, errorCode.status(), request);
	}

	// HTTP 5xx 응답에 해당하는 예외만 기록합니다.
	//
	// 프레임워크는 처리된 예외를 기본적으로 DEBUG 수준에서 기록합니다. 운영 환경에서는 로그 수준을 높이지
	// 않으므로, 이 지점에서 예외를 기록하지 않으면 서버 오류의 원인을 확인하기 어렵습니다. 에러 응답에도 내부
	// 예외 메시지를 포함하지 않으므로 별도의 예외 로그가 필요합니다.
	//
	// 외부 의존 서비스 장애는 WARN, 서버 내부 오류는 ERROR 수준으로 기록합니다. 외부 의존 서비스 장애는 외부
	// 시스템의 상태를 확인해야 하고, 서버 내부 오류는 애플리케이션 구현을 점검해야 하므로 로그 수준을
	// 구분합니다. 두 경우 모두 스택 트레이스를 포함합니다.
	//
	// HTTP 4xx 응답은 별도의 예외 로그를 남기지 않습니다. 해당 요청의 응답 상태 코드는 접근 로그에서 확인할 수
	// 있습니다.
	private void logIfServerError(Exception exception, ErrorCode errorCode) {
		if (!errorCode.status().is5xxServerError()) {
			return;
		}
		if (errorCode == ErrorCode.COMMON_SERVICE_UNAVAILABLE) {
			this.logger.warn(errorCode.name(), exception);
			return;
		}
		this.logger.error(errorCode.name(), exception);
	}

	// JSON 변환 단계에서 요청 본문이 읽기 제약을 초과하면 본문 읽기 실패 예외로 전달됩니다. 이 경우 일반적인
	// 요청 형식 오류와 구분해 본문 크기 초과 에러를 반환하도록 원인 예외를 확인합니다.
	//
	// 읽기 제약은 문서 길이, 문자열 길이, 중첩 깊이처럼 요청의 크기와 복잡도를 제한하는 규칙이므로 동일한 에러
	// 코드로 처리합니다.
	private boolean exceedsReadConstraints(HttpMessageNotReadableException exception) {
		for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
			if (cause instanceof StreamConstraintsException) {
				return true;
			}
		}
		return false;
	}

	// 검증 실패 사유에는 검증 라이브러리가 생성한 기본 메시지를 사용합니다.
	//
	// 해당 메시지는 요청 로케일에 따라 달라질 수 있으므로, API 명세에서 정의한 영어 문구를 일관되게 반환하도록
	// 애플리케이션 설정에서 로케일을 고정합니다.
	private InvalidFormatException invalidFormat(HttpMessageNotReadableException exception) {
		for (Throwable cause = exception.getCause(); cause != null; cause = cause.getCause()) {
			if (cause instanceof InvalidFormatException invalidFormat) {
				return invalidFormat;
			}
		}
		return null;
	}

	private InvalidField invalidField(InvalidFormatException exception) {
		StringBuilder field = new StringBuilder();
		for (JacksonException.Reference reference : exception.getPath()) {
			if (reference.getPropertyName() != null) {
				if (!field.isEmpty()) {
					field.append('.');
				}
				field.append(reference.getPropertyName());
			}
			else if (reference.getIndex() >= 0) {
				field.append('[').append(reference.getIndex()).append(']');
			}
		}
		Class<?> targetType = exception.getTargetType();
		String reason = targetType != null && targetType.isEnum() ? "must be one of the defined values"
				: "must be a valid value";
		return new InvalidField(!field.isEmpty() ? field.toString() : UNKNOWN_FIELD, reason);
	}

	private List<InvalidField> invalidFields(BindingResult bindingResult) {
		return bindingResult.getFieldErrors()
				.stream()
				.map(this::invalidField)
				.toList();
	}

	private List<InvalidField> invalidFields(HandlerMethodValidationException exception) {
		return exception.getParameterValidationResults()
				.stream()
				.flatMap(result -> result.getResolvableErrors()
						.stream()
						.map(error -> new InvalidField(parameterName(result.getMethodParameter().getParameterName()),
								error.getDefaultMessage())))
				.toList();
	}

	private InvalidField invalidField(FieldError fieldError) {
		return new InvalidField(fieldError.getField(), fieldError.getDefaultMessage());
	}

	private InvalidField invalidField(TypeMismatchException exception) {
		String field = exception instanceof MethodArgumentTypeMismatchException mismatch ? mismatch.getName()
				: exception.getPropertyName();
		Class<?> requiredType = exception.getRequiredType();
		String reason = requiredType != null ? "must be a valid " + requiredType.getSimpleName()
				: "must be a valid value";
		return new InvalidField(parameterName(field), reason);
	}

	private String parameterName(String name) {
		return name != null ? name : UNKNOWN_FIELD;
	}

}
