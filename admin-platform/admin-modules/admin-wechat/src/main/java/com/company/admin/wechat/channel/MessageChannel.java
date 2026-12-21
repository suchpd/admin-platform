package com.company.admin.wechat.channel;

/**
 * 消息渠道 SPI。新增渠道只需实现本接口并注册为 Bean，调度器自动发现。
 */
public interface MessageChannel {

    /** 渠道类型 */
    ChannelType type();

    /**
     * 当前渠道是否可用。未认证的公众号返回 false，调度器会跳过。
     */
    boolean available();

    /**
     * 发送消息。
     *
     * @return true 表示发送成功
     */
    boolean send(MessageRequest request);
}
