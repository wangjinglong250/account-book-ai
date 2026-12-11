package account.ai.exception;

import lombok.Getter;
import org.springframework.http.HttpStatus;

/** 业务异常，携带稳定的数字错误码，HTTP 状态由错误码推导 */
@Getter
public class BizException extends RuntimeException {

    private final Integer code;
    private final String message;

    public BizException(ErrorCode errorCode) {
        this(errorCode, errorCode.getMessage(), null);
    }

    public BizException(ErrorCode errorCode, String message) {
        this(errorCode, message, null);
    }

    public BizException(Integer code, String message) {
        super(message);
        this.code = code;
        this.message = message;
    }

    public BizException(String message) {
        this(ErrorCode.INTERNAL_ERROR.getCode(), message);
    }

    public BizException(String message, Throwable cause) {
        super(message, cause);
        this.code = ErrorCode.INTERNAL_ERROR.getCode();
        this.message = message;
    }

    public BizException(ErrorCode errorCode, String message, Throwable cause) {
        super(message, cause);
        this.code = errorCode.getCode();
        this.message = message;
    }

    /** 错误码本身是 HTTP 状态时直接对应，业务错误码（如 11004）统一按 400 返回 */
    public HttpStatus getStatus() {
        HttpStatus status = HttpStatus.resolve(code);
        return status != null ? status : HttpStatus.BAD_REQUEST;
    }
}
