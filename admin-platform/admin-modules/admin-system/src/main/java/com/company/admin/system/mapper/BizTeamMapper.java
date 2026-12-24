package com.company.admin.system.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.system.domain.BizTeam;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface BizTeamMapper extends BaseMapper<BizTeam> {

    @Select("SELECT id FROM biz_team WHERE leader_id = #{userId} AND del_flag = 0")
    List<Long> selectTeamIdsByLeader(@Param("userId") Long userId);

    @Select("SELECT COUNT(1) FROM biz_team WHERE leader_id = #{userId} AND del_flag = 0")
    long countByLeader(@Param("userId") Long userId);

    @Select("SELECT COUNT(1) FROM biz_team WHERE name = #{name} AND del_flag = 0 AND (#{excludeId} IS NULL OR id <> #{excludeId})")
    long countByName(@Param("name") String name, @Param("excludeId") Long excludeId);
}