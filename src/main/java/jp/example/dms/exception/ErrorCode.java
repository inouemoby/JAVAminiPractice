package jp.example.dms.exception;

import org.springframework.http.HttpStatus;

/**
 * Fixed error codes defined by the error policy.
 * Do not add error codes that are not defined in the design documents.
 */
public enum ErrorCode {

    VALIDATION_ERROR("E-LG-001", HttpStatus.BAD_REQUEST, "入力内容に誤りがあります。"),
    INVALID_STATUS_TRANSITION("E-LG-002", HttpStatus.BAD_REQUEST, "ステータス遷移が不正です。"),
    AUTHENTICATION_ERROR("E-LG-401", HttpStatus.UNAUTHORIZED, "認証エラーです。"),
    DELIVERY_NOT_FOUND("E-LG-404", HttpStatus.NOT_FOUND, "指定された配送伝票が存在しません。"),
    OPTIMISTIC_LOCK_CONFLICT("E-LG-409", HttpStatus.CONFLICT, "他の更新と競合しました。再度お試しください。"),
    SYSTEM_ERROR("E-LG-500", HttpStatus.INTERNAL_SERVER_ERROR, "システムエラーが発生しました。");

    private final String code;
    private final HttpStatus httpStatus;
    private final String defaultMessage;

    ErrorCode(String code, HttpStatus httpStatus, String defaultMessage) {
        this.code = code;
        this.httpStatus = httpStatus;
        this.defaultMessage = defaultMessage;
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getHttpStatus() {
        return httpStatus;
    }

    public String getDefaultMessage() {
        return defaultMessage;
    }
}
