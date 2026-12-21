package com.company.admin.wechat.channel;

import java.util.Map;

/**
 * 统一消息请求。业务方只描述"发给谁、用哪个模板、什么内容"，
 * 不关心最终走站内信还是微信。
 *
 * @param userId       接收人用户ID
 * @param templateCode 业务模板编码，如 APPROVAL_PASS
 * @param title        标题
 * @param content      正文
 * @param params       模板变量，键为变量名
 */
public record MessageRequest(
        Long userId,
        String templateCode,
        String title,
        String content,
        Map<String, String> params
) {

    public MessageRequest {
        if (params == null) {
            params = Map.of();
        }
    }
}
