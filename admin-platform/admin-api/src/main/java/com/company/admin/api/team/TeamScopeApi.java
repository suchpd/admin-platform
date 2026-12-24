package com.company.admin.api.team;

import java.util.List;

/**
 * 团队数据范围契约。由 admin-system 实现，供工作台/任务聚合等模块调用。
 */
public interface TeamScopeApi {

    /**
     * 当前用户的数据范围 userId 集合：所负责团队的全部成员 + 本人；非团队负责人仅本人。
     */
    List<Long> resolveScopeUserIds(Long userId);

    /** 是否至少是一个团队的负责人 */
    boolean isTeamLeader(Long userId);

    /** 当前用户所属团队（最近加入的一条）的成员数；无团队返回 0 */
    long countTeamMembers(Long userId);
}