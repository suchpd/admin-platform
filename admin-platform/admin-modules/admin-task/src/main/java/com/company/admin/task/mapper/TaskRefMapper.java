package com.company.admin.task.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

/**
 * 跨表只读校验（项目/模块/里程碑/用户/迭代/团队）。
 */
@Mapper
public interface TaskRefMapper {

    @Select("SELECT COUNT(1) FROM biz_project WHERE id = #{id} AND del_flag = 0")
    long countProject(@Param("id") Long id);

    @Select("SELECT COUNT(1) FROM biz_module WHERE id = #{moduleId} AND project_id = #{projectId} AND del_flag = 0")
    long countModuleInProject(@Param("projectId") Long projectId, @Param("moduleId") Long moduleId);

    @Select("SELECT COUNT(1) FROM biz_module WHERE parent_id = #{moduleId} AND del_flag = 0")
    long countModuleChildren(@Param("moduleId") Long moduleId);

    @Select("SELECT COUNT(1) FROM biz_milestone WHERE id = #{milestoneId} AND project_id = #{projectId} AND del_flag = 0")
    long countMilestoneInProject(@Param("projectId") Long projectId, @Param("milestoneId") Long milestoneId);

    @Select("SELECT COUNT(1) FROM sys_user WHERE user_id = #{userId} AND del_flag = 0")
    long countUser(@Param("userId") Long userId);

    @Select("SELECT COUNT(1) FROM biz_iteration WHERE id = #{id} AND del_flag = 0")
    long countIteration(@Param("id") Long id);

    @Select("SELECT status FROM biz_iteration WHERE id = #{id} AND del_flag = 0")
    String selectIterationStatus(@Param("id") Long id);

    @Select("SELECT project_id FROM biz_iteration WHERE id = #{id} AND del_flag = 0")
    Long selectIterationProjectId(@Param("id") Long id);

    @Select("SELECT COUNT(1) FROM biz_team WHERE id = #{teamId} AND del_flag = 0")
    long countTeam(@Param("teamId") Long teamId);

    @Select("SELECT user_id FROM sys_user WHERE del_flag = 0 AND (username = #{kw} OR nickname = #{kw}) ORDER BY user_id ASC LIMIT 1")
    java.util.List<Long> findUserIdsByKeyword(@Param("kw") String kw);
}