package com.company.admin.wechat.service;

import com.company.admin.wechat.channel.MessageDispatcher;
import com.company.admin.wechat.channel.MessageRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

/**
 * 消息中心对外入口。业务方只调这里，不直接接触渠道实现。
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class MessageService {

    private final MessageDispatcher dispatcher;

    /**
     * 异步发送，适用于审批结果、告警等不阻塞主流程的场景。
     */
    @Async("messageExecutor")
    public void sendAsync(MessageRequest request) {
        try {
            dispatcher.dispatch(request);
        } catch (Exception e) {
            log.error("异步消息发送失败: userId={}, templateCode={}",
                    request.userId(), request.templateCode(), e);
        }
    }

    /**
     * 同步发送，适用于必须确认送达的场景。
     */
    public void send(MessageRequest request) {
        dispatcher.dispatch(request);
    }
}
