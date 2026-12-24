package com.company.admin.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.api.common.UserBasic;
import com.company.admin.project.domain.BizProject;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BizProjectMapper extends BaseMapper<BizProject> {

    @Select("""
            <script>
            SELECT user_id AS userId, username, nickname FROM sys_user
            WHERE del_flag = 0 AND user_id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    List<UserBasic> selectUserBasics(@Param("ids") List<Long> ids);

    @Select("SELECT COUNT(1) FROM biz_iteration WHERE project_id = #{projectId} AND status = 'ongoing' AND del_flag = 0")
    long countOngoingIterations(@Param("projectId") Long projectId);

    @Select("SELECT status AS status, COUNT(1) AS cnt FROM biz_task WHERE project_id = #{projectId} AND del_flag = 0 GROUP BY status")
    List<java.util.Map<String, Object>> countTaskByStatus(@Param("projectId") Long projectId);
}