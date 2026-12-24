package com.company.admin.collab.mapper;

import com.company.admin.api.common.UserBasic;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;
import java.util.Map;

/**
 * 协同域跨表只读查询。
 */
@Mapper
public interface CollabRefMapper {

    @Select("""
            <script>
            SELECT user_id, username, nickname FROM sys_user WHERE del_flag = 0 AND user_id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    List<UserBasic> selectUserBasics(@Param("ids") List<Long> ids);

    @Select("SELECT id, name FROM biz_project WHERE del_flag = 0")
    List<Map<String, Object>> selectAllProjects();

    @Select("SELECT COUNT(1) FROM biz_project WHERE id = #{id} AND del_flag = 0")
    long countProject(@Param("id") Long id);

    @Select("SELECT user_id FROM biz_project_member WHERE project_id = #{projectId} AND del_flag = 0")
    List<Long> selectProjectMemberUserIds(@Param("projectId") Long projectId);

    @Select("SELECT manager_id FROM biz_project WHERE id = #{id} AND del_flag = 0")
    Long selectProjectManagerId(@Param("id") Long id);
}