package com.company.admin.task.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.task.domain.BizTaskDependency;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BizTaskDependencyMapper extends BaseMapper<BizTaskDependency> {

    @Select("""
            SELECT d.*, t1.title AS task_title, t1.status AS task_status,
                   t2.title AS predecessor_title, t2.status AS predecessor_status
            FROM biz_task_dependency d
            LEFT JOIN biz_task t1 ON t1.id = d.task_id
            LEFT JOIN biz_task t2 ON t2.id = d.predecessor_id
            WHERE d.del_flag = 0
              AND (d.task_id = #{taskId} OR d.predecessor_id = #{taskId})
            ORDER BY d.id DESC
            """)
    List<BizTaskDependency> selectByTaskId(@Param("taskId") Long taskId);

    @Select("""
            SELECT d.*, t1.title AS task_title, t1.status AS task_status,
                   t2.title AS predecessor_title, t2.status AS predecessor_status
            FROM biz_task_dependency d
            LEFT JOIN biz_task t1 ON t1.id = d.task_id
            LEFT JOIN biz_task t2 ON t2.id = d.predecessor_id
            WHERE d.del_flag = 0 AND t1.project_id = #{projectId}
            ORDER BY d.id DESC
            """)
    List<BizTaskDependency> selectByProjectId(@Param("projectId") Long projectId);
}