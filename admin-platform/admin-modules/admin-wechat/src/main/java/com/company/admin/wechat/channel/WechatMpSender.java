package com.company.admin.wechat.channel;

import com.company.admin.framework.config.AdminProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 微信公众号渠道。
 *
 * <p>当前公众号未认证，{@link #available()} 返回 false，调度器自动跳过，
 * 不影响站内信链路。认证通过后：</p>
 * <ol>
 *   <li>在 sys_wechat_config 配置 AppID / Secret / Token</li>
 *   <li>把 admin.wechat.enabled 置为 true</li>
 *   <li>在 send 中接入 WxMpService.sendTemplateMsg，无需改动业务代码</li>
 * </ol>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class WechatMpSender implements MessageChannel {

    private final AdminProperties properties;

    @Override
    public ChannelType type() {
        return ChannelType.WECHAT;
    }

    @Override
    public boolean available() {
        return properties.getWechat().isEnabled();
    }

    @Override
    public boolean send(MessageRequest request) {
        if (!available()) {
            log.debug("公众号能力未启用，跳过微信渠道: userId={}", request.userId());
            return false;
        }
        // TODO 认证后接入：
        //   1. 按 userId 查 sys_user_wechat 取 openid
        //   2. 按 templateCode 查 sys_message_template 取微信模板ID
        //   3. wxMpService.getTemplateMsgService().sendTemplateMsg(...)
        log.info("[微信] 待接入模板消息: userId={}, templateCode={}", request.userId(), request.templateCode());
        return true;
    }
}
