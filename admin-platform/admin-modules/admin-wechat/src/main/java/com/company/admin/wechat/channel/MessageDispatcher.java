package com.company.admin.wechat.channel;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 消息调度器：按渠道依次投递，任一成功即视为已送达。
 * <p>单个渠道异常不影响其他渠道，全部失败才记告警。</p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class MessageDispatcher {

    /** Spring 自动注入所有 MessageChannel 实现 */
    private final List<MessageChannel> channels;

    public void dispatch(MessageRequest request) {
        boolean anySuccess = false;
        for (MessageChannel channel : channels) {
            if (!channel.available()) {
                continue;
            }
            try {
                if (channel.send(request)) {
                    anySuccess = true;
                }
            } catch (Exception e) {
                log.error("消息渠道投递异常: channel={}, userId={}", channel.type(), request.userId(), e);
            }
        }
        if (!anySuccess) {
            log.warn("所有消息渠道均未送达: userId={}, templateCode={}",
                    request.userId(), request.templateCode());
        }
        // TODO 落库 sys_message_record，记录每个渠道的发送状态与重试次数
    }
}
