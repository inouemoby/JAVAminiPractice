package jp.example.dms.exception;

/**
 * Exception for unexpected system errors.
 * Target error code: E-LG-500.
 */
public class SystemException extends RuntimeException {

    private final ErrorCode errorCode;

    public SystemException(String message, Throwable cause) {
        super(message, cause);
        this.errorCode = ErrorCode.SYSTEM_ERROR;
    }

    public SystemException(Throwable cause) {
        super(ErrorCode.SYSTEM_ERROR.getDefaultMessage(), cause);
        this.errorCode = ErrorCode.SYSTEM_ERROR;
    }

    public ErrorCode getErrorCode() {
        return errorCode;
    }
}
