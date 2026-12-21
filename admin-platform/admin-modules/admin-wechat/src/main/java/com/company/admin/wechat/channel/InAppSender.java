package com.company.admin.wechat.channel;

import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 站内信渠道。始终可用，是消息的最低保障通道。
 * <p>骨架阶段只打日志；正式接入时改为写入 sys_message_record。</p>
 */
@Slf4j
@Component
public class InAppSender implements MessageChannel {

    @Override
    public ChannelType type() {
        return ChannelType.INAPP;
    }

    @Override
    public boolean available() {
        return true;
    }

    @Override
    public boolean send(MessageRequest request) {
        // TODO 写入 sys_message_record，供前端消息中心读取
        log.info("[站内信] userId={}, title={}, content={}",
                request.userId(), request.title(), request.content());
        return true;
    }
}
