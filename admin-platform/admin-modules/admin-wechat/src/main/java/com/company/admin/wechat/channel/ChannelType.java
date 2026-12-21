package com.company.admin.wechat.channel;

/**
 * 消息渠道。
 */
public enum ChannelType {

    /** 站内信，始终可用 */
    INAPP,

    /** 微信公众号模板消息 / 订阅消息 */
    WECHAT,

    /** 邮件 */
    MAIL,

    /** 短信 */
    SMS
}
