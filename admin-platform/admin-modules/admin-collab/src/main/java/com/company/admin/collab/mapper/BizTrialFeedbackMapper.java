package com.company.admin.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.collab.domain.BizTrialFeedback;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface BizTrialFeedbackMapper extends BaseMapper<BizTrialFeedback> {

    @Select("SELECT feedback_no FROM biz_trial_feedback WHERE feedback_no LIKE CONCAT(#{prefix}, '%') ORDER BY feedback_no DESC LIMIT 1")
    String selectMaxFeedbackNo(@Param("prefix") String prefix);
}