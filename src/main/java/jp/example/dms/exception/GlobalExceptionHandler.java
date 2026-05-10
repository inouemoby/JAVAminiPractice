package jp.example.dms.exception;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.ConstraintViolationException;
import jp.example.dms.dto.response.ErrorResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * Global exception handler based on the error policy.
 * Business errors are logged as WARN with errorCode and deliveryId.
 * System errors are logged as ERROR with errorCode, deliveryId and stackTrace.
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ErrorResponse> handleMethodArgumentNotValid(
            MethodArgumentNotValidException ex, HttpServletRequest request) {
        ErrorCode errorCode = ErrorCode.VALIDATION_ERROR;
        String deliveryId = extractDeliveryId(request);
        LOGGER.warn("business error occurred. errorCode={}, deliveryId={}", errorCode.getCode(), deliveryId);
        return buildResponse(errorCode, errorCode.getDefaultMessage());
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ErrorResponse> handleConstraintViolation(
            ConstraintViolationException ex, HttpServletRequest request) {
        ErrorCode errorCode = ErrorCode.VALIDATION_ERROR;
        String deliveryId = extractDeliveryId(request);
        LOGGER.warn("business error occurred. errorCode={}, deliveryId={}", errorCode.getCode(), deliveryId);
        return buildResponse(errorCode, errorCode.getDefaultMessage());
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleHttpMessageNotReadable(
            HttpMessageNotReadableException ex, HttpServletRequest request) {
        ErrorCode errorCode = ErrorCode.VALIDATION_ERROR;
        String deliveryId = extractDeliveryId(request);
        LOGGER.warn("business error occurred. errorCode={}, deliveryId={}", errorCode.getCode(), deliveryId);
        return buildResponse(errorCode, errorCode.getDefaultMessage());
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ErrorResponse> handleBusinessException(
            BusinessException ex, HttpServletRequest request) {
        ErrorCode errorCode = ex.getErrorCode();
        String deliveryId = extractDeliveryId(request);
        LOGGER.warn("business error occurred. errorCode={}, deliveryId={}", errorCode.getCode(), deliveryId);
        return buildResponse(errorCode, ex.getMessage());
    }

    @ExceptionHandler(SystemException.class)
    public ResponseEntity<ErrorResponse> handleSystemException(
            SystemException ex, HttpServletRequest request) {
        ErrorCode errorCode = ex.getErrorCode();
        String deliveryId = extractDeliveryId(request);
        LOGGER.error("system error occurred. errorCode={}, deliveryId={}", errorCode.getCode(), deliveryId, ex);
        return buildResponse(errorCode, errorCode.getDefaultMessage());
    }

    @ExceptionHandler(RuntimeException.class)
    public ResponseEntity<ErrorResponse> handleUnexpectedRuntimeException(
            RuntimeException ex, HttpServletRequest request) {
        ErrorCode errorCode = ErrorCode.SYSTEM_ERROR;
        String deliveryId = extractDeliveryId(request);
        LOGGER.error("unexpected system error occurred. errorCode={}, deliveryId={}", errorCode.getCode(), deliveryId, ex);
        return buildResponse(errorCode, errorCode.getDefaultMessage());
    }

    private ResponseEntity<ErrorResponse> buildResponse(ErrorCode errorCode, String message) {
        ErrorResponse response = new ErrorResponse(errorCode.getCode(), message);
        return ResponseEntity.status(errorCode.getHttpStatus()).body(response);
    }

    private String extractDeliveryId(HttpServletRequest request) {
        String uri = request.getRequestURI();
        String[] parts = uri.split("/");
        if (parts.length >= 5) {
            return parts[4];
        }
        return "N/A";
    }
}
