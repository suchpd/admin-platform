package com.company.admin.collab.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.company.admin.collab.domain.BizKnowledgeArticle;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface BizKnowledgeArticleMapper extends BaseMapper<BizKnowledgeArticle> {

    @Update("UPDATE biz_knowledge_article SET view_count = view_count + 1 WHERE id = #{id} AND del_flag = 0")
    int incrementView(@Param("id") Long id);

    @Update("UPDATE biz_knowledge_article SET like_count = like_count + 1 WHERE id = #{id} AND del_flag = 0")
    int incrementLike(@Param("id") Long id);
}