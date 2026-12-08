package account.ai.exception;

import org.springframework.http.HttpStatus;

/** 业务异常，携带稳定的错误码与 HTTP 状态 */
public class BizException extends RuntimeException {

    private final String code;
    private final HttpStatus status;

    public BizException(String code, String message, HttpStatus status) {
        super(message);
        this.code = code;
        this.status = status;
    }

    public String getCode() {
        return code;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
