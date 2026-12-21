package com.company.admin.common.enums;

import lombok.Getter;

/**
 * 统一错误码。
 * <p>
 * 分段约定：
 * <ul>
 *     <li>200          成功</li>
 *     <li>4xxxx        客户端错误（参数、登录、权限）</li>
 *     <li>5xxxx        服务端错误</li>
 *     <li>6xxxx        业务错误</li>
 *     <li>7xxxx        第三方集成错误</li>
 * </ul>
 */
@Getter
public enum ResultCode {

    SUCCESS(200, "操作成功"),
    FAIL(500, "操作失败"),

    // ===== 4xxxx 客户端 =====
    PARAM_ERROR(40001, "参数校验失败"),
    UNAUTHORIZED(40101, "登录已过期，请重新登录"),
    LOGIN_FAIL(40102, "账号或密码错误"),
    ACCOUNT_LOCKED(40103, "账号已被锁定，请稍后再试"),
    ACCOUNT_DISABLED(40104, "账号已停用，请联系管理员"),
    LOGIN_CAPTCHA_ERROR(40105, "验证码错误或已过期"),
    FORBIDDEN(40301, "无访问权限"),
    REPEAT_SUBMIT(40302, "请勿重复提交"),

    // ===== 5xxxx 服务端 =====
    SERVER_ERROR(50001, "系统繁忙，请稍后再试"),
    DB_ERROR(50002, "数据库操作异常"),

    // ===== 6xxxx 业务 =====
    DATA_NOT_EXIST(60001, "数据不存在"),
    DATA_DUPLICATE(60002, "数据已存在"),
    OPERATION_NOT_ALLOWED(60003, "当前状态不允许该操作"),
    DATA_SCOPE_DENIED(60004, "无权访问该数据"),

    // ===== 7xxxx 第三方 =====
    WX_ERROR(70001, "微信接口调用失败"),
    WX_UNBOUND(70002, "当前账号未绑定微信"),
    WX_NOT_ENABLED(70003, "公众号能力未启用");

    private final int code;
    private final String msg;

    ResultCode(int code, String msg) {
        this.code = code;
        this.msg = msg;
    }
}
