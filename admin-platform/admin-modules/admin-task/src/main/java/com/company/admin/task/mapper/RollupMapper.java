package com.company.admin.task.mapper;

import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * 进度汇总（模块/里程碑/项目）。
 */
@Mapper
public interface RollupMapper {

    @Select("SELECT id, parent_id, level, name FROM biz_module WHERE project_id = #{projectId} AND del_flag = 0")
    List<Map<String, Object>> selectModules(@Param("projectId") Long projectId);

    @Select("SELECT id FROM biz_milestone WHERE project_id = #{projectId} AND del_flag = 0")
    List<Long> selectMilestoneIds(@Param("projectId") Long projectId);

    @Update("""
            UPDATE biz_module SET progress = #{progress}, total_tasks = #{totalTasks}, completed_tasks = #{completedTasks},
                   total_hours = #{totalHours}, completed_hours = #{completedHours}, update_time = NOW()
            WHERE id = #{id} AND del_flag = 0
            """)
    int updateModule(@Param("id") Long id, @Param("progress") BigDecimal progress,
                     @Param("totalTasks") int totalTasks, @Param("completedTasks") int completedTasks,
                     @Param("totalHours") BigDecimal totalHours, @Param("completedHours") BigDecimal completedHours);

    @Update("""
            UPDATE biz_milestone SET progress = #{progress}, total_tasks = #{totalTasks}, completed_tasks = #{completedTasks},
                   total_hours = #{totalHours}, completed_hours = #{completedHours}, update_time = NOW()
            WHERE id = #{id} AND del_flag = 0
            """)
    int updateMilestone(@Param("id") Long id, @Param("progress") BigDecimal progress,
                        @Param("totalTasks") int totalTasks, @Param("completedTasks") int completedTasks,
                        @Param("totalHours") BigDecimal totalHours, @Param("completedHours") BigDecimal completedHours);

    @Update("""
            UPDATE biz_project SET progress = #{progress}, total_tasks = #{totalTasks}, completed_tasks = #{completedTasks},
                   total_hours = #{totalHours}, completed_hours = #{completedHours}, update_time = NOW()
            WHERE id = #{id} AND del_flag = 0
            """)
    int updateProject(@Param("id") Long id, @Param("progress") BigDecimal progress,
                      @Param("totalTasks") int totalTasks, @Param("completedTasks") int completedTasks,
                      @Param("totalHours") BigDecimal totalHours, @Param("completedHours") BigDecimal completedHours);
}