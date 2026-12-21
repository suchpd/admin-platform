/**
 * 工作流模块（Flowable）。
 *
 * <p>当前为骨架阶段，引擎依赖在 {@code pom.xml} 中保持注释状态，
 * 避免 Flowable 表未初始化导致应用启动失败。M4 阶段启用步骤：</p>
 * <ol>
 *   <li>放开 {@code flowable-spring-boot-starter-process} 依赖</li>
 *   <li>执行 Flowable 官方建表脚本到独立 schema</li>
 *   <li>配置 {@code flowable.database-schema-update: false}</li>
 *   <li>实现 {@code TaskAssignmentHandler}，把 candidateGroups 映射到系统角色</li>
 * </ol>
 */
package com.company.admin.workflow;
