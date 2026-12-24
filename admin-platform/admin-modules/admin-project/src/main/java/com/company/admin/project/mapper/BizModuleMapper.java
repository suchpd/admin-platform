package com.company.admin.project.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.project.domain.BizModule;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;

@Mapper
public interface BizModuleMapper extends BaseMapper<BizModule> {

    @Select("SELECT COUNT(1) FROM biz_task WHERE module_id = #{moduleId} AND del_flag = 0")
    long countTasksByModule(@Param("moduleId") Long moduleId);

    @Update("""
            <script>
            UPDATE biz_module SET level = level + #{delta}
            WHERE project_id = #{projectId} AND del_flag = 0 AND id IN
            <foreach collection="ids" item="id" open="(" separator="," close=")">#{id}</foreach>
            </script>
            """)
    int shiftLevels(@Param("projectId") Long projectId, @Param("ids") List<Long> ids, @Param("delta") int delta);
}