package jp.example.dms.dto.response;

/**
 * Error response format defined by the error policy.
 * Example: { "errorCode": "E-LG-002", "message": "ステータス遷移が不正です。" }
 */
public record ErrorResponse(String errorCode, String message) {
}
