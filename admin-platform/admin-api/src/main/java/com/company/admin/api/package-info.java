/**
 * 跨模块契约层。
 *
 * <p>业务模块之间<b>禁止</b>直接依赖，需要协作时把接口与 DTO 定义在本包，
 * 由实现方提供 Bean，调用方注入接口。这样将来拆分为微服务时，
 * 只需把本地调用换成 HTTP/RPC 调用，业务代码不动。</p>
 *
 * <p>当前为空骨架，待出现跨模块调用需求时再添加：
 * 例如 {@code com.company.admin.api.system.UserApi}、
 * {@code com.company.admin.api.message.MessageApi}。</p>
 */
package com.company.admin.api;
