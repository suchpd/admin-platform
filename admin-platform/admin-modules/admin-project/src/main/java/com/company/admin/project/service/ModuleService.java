package com.company.admin.project.service;

import com.company.admin.project.domain.BizModule;
import com.company.admin.project.dto.ProjectDto;

import java.util.List;

/**
 * 模块树服务。
 */
public interface ModuleService {

    List<BizModule> tree(Long projectId);

    List<BizModule> leaves(Long projectId);

    BizModule detail(Long id);

    boolean canAddChild(Long id);

    Long create(ProjectDto.ModuleSaveReq req);

    void update(Long id, ProjectDto.ModuleSaveReq req);

    void move(Long id, ProjectDto.ModuleMoveReq req);

    void delete(Long id);

    void refreshStats(Long projectId);
}