package com.company.admin.task.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.company.admin.api.common.UserBasic;
import com.company.admin.task.domain.BizTask;
import com.company.admin.task.dto.TaskDto;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BizTaskMapper extends BaseMapper<BizTask> {

    @Select("""
            <script>
            SELECT t.*, u.nickname AS assignee_name, p.name AS project_name,
                   i.name AS iteration_name, m.name AS module_name, tm.name AS team_name
            FROM biz_task t
            LEFT JOIN sys_user u ON u.user_id = t.assignee_id
            LEFT JOIN biz_project p ON p.id = t.project_id
            LEFT JOIN biz_iteration i ON i.id = t.iteration_id
            LEFT JOIN biz_module m ON m.id = t.module_id
            LEFT JOIN biz_team tm ON tm.id = t.team_id
            WHERE t.del_flag = 0
            <if test="q.projectId != null"> AND t.project_id = #{q.projectId}</if>
            <if test="q.iterationId != null"> AND t.iteration_id = #{q.iterationId}</if>
            <if test="q.milestoneId != null"> AND t.milestone_id = #{q.milestoneId}</if>
            <if test="q.moduleId != null"> AND t.module_id = #{q.moduleId}</if>
            <if test="q.status != null and q.status != ''"> AND t.status = #{q.status}</if>
            <if test="q.priority != null and q.priority != ''"> AND t.priority = #{q.priority}</if>
            <if test="q.assigneeId != null"> AND t.assignee_id = #{q.assigneeId}</if>
            <if test="q.teamId != null"> AND t.team_id = #{q.teamId}</if>
            <if test="q.keyword != null and q.keyword != ''"> AND t.title LIKE CONCAT('%', #{q.keyword}, '%')</if>
            <if test="q.unassigned != null and q.unassigned"> AND (t.iteration_id IS NULL OR t.iteration_id = 0)</if>
            <if test="q.notDone != null and q.notDone"> AND t.status != 'DONE'</if>
            <if test="q.startDateFrom != null"> AND t.start_date &gt;= #{q.startDateFrom}</if>
            <if test="q.startDateTo != null"> AND t.start_date &lt;= #{q.startDateTo}</if>
            <if test="q.dueDateFrom != null"> AND t.due_date &gt;= #{q.dueDateFrom}</if>
            <if test="q.dueDateTo != null"> AND t.due_date &lt;= #{q.dueDateTo}</if>
            ORDER BY t.id DESC
            </script>
            """)
    IPage<BizTask> selectTaskPage(IPage<BizTask> page, @Param("q") TaskDto.TaskQuery q);

    @Select("""
            <script>
            SELECT user_id, username, nickname
            FROM sys_user
            WHERE del_flag = 0 AND user_id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    List<UserBasic> selectUserBasics(@Param("ids") List<Long> ids);

    @Select("SELECT nickname FROM sys_user WHERE user_id = #{id} LIMIT 1")
    String selectNickname(@Param("id") Long id);
}