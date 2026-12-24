package com.company.admin.task.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.task.domain.BizCrossTeamDependency;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BizCrossTeamDependencyMapper extends BaseMapper<BizCrossTeamDependency> {

    @Select("""
            <script>
            SELECT d.*, t.title AS task_title, tf.name AS from_team_name, tt.name AS to_team_name
            FROM biz_cross_team_dependency d
            LEFT JOIN biz_task t ON t.id = d.task_id
            LEFT JOIN biz_team tf ON tf.id = d.from_team_id
            LEFT JOIN biz_team tt ON tt.id = d.to_team_id
            WHERE d.del_flag = 0
            <if test="projectId != null"> AND d.project_id = #{projectId}</if>
            <if test="status != null and status != ''"> AND d.status = #{status}</if>
            <if test="toTeamId != null"> AND d.to_team_id = #{toTeamId}</if>
            ORDER BY d.id DESC
            </script>
            """)
    List<BizCrossTeamDependency> selectDetail(@Param("projectId") Long projectId, @Param("status") String status,
                                              @Param("toTeamId") Long toTeamId);
}