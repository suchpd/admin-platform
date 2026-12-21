package com.company.admin.system.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 刷新令牌请求。
 *
 * <p>刷新令牌必须放在请求体里传递，不能走 URL 参数——否则会落进
 * Nginx / 网关的 access log 和浏览器历史，等同于把长期凭证明文留痕。</p>
 */
@Data
public class RefreshTokenReq {

    @NotBlank(message = "刷新令牌不能为空")
    private String refreshToken;
}
