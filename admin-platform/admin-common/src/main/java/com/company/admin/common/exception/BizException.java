package com.company.admin.common.exception;

import com.company.admin.common.enums.ResultCode;
import lombok.Getter;

import java.io.Serial;

/**
 * 业务异常。业务代码中主动抛出，由全局异常处理器统一转换为响应体。
 * <p>禁止用它承载系统级错误（数据库异常等），那些交给兜底处理。</p>
 */
@Getter
public class BizException extends RuntimeException {

    @Serial
    private static final long serialVersionUID = 1L;

    private final int code;

    public BizException(String msg) {
        super(msg);
        this.code = ResultCode.FAIL.getCode();
    }

    public BizException(ResultCode resultCode) {
        super(resultCode.getMsg());
        this.code = resultCode.getCode();
    }

    public BizException(ResultCode resultCode, String msg) {
        super(msg);
        this.code = resultCode.getCode();
    }

    public BizException(int code, String msg) {
        super(msg);
        this.code = code;
    }

    /** 断言为真，否则抛业务异常 */
    public static void isTrue(boolean expression, String msg) {
        if (!expression) {
            throw new BizException(msg);
        }
    }

    /** 断言对象非空，否则抛业务异常 */
    public static void notNull(Object obj, ResultCode resultCode) {
        if (obj == null) {
            throw new BizException(resultCode);
        }
    }
}
