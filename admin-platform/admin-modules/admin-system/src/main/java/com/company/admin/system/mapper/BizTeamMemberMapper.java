package com.company.admin.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.system.domain.BizTeamMember;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BizTeamMemberMapper extends BaseMapper<BizTeamMember> {

    @Select("SELECT team_id FROM biz_team_member WHERE user_id = #{userId} AND del_flag = 0 ORDER BY id DESC LIMIT 1")
    Long selectLatestTeamId(@Param("userId") Long userId);

    @Select("SELECT COUNT(1) FROM biz_team_member WHERE team_id = #{teamId} AND del_flag = 0")
    long countByTeamId(@Param("teamId") Long teamId);

    @Select("SELECT COUNT(1) FROM biz_team_member WHERE team_id = #{teamId} AND user_id = #{userId} AND del_flag = 0")
    long countByTeamAndUser(@Param("teamId") Long teamId, @Param("userId") Long userId);

    @Select("""
            <script>
            SELECT team_id, COUNT(1) AS cnt FROM biz_team_member
            WHERE del_flag = 0 AND team_id IN
            <foreach collection="teamIds" item="id" open="(" separator="," close=")">#{id}</foreach>
            GROUP BY team_id
            </script>
            """)
    List<java.util.Map<String, Object>> countGroupByTeamIds(@Param("teamIds") List<Long> teamIds);
}