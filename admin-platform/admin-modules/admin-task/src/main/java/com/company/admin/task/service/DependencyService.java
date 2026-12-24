package com.company.admin.task.service;

import com.company.admin.task.domain.BizCrossTeamDependency;
import com.company.admin.task.domain.BizTaskDependency;
import com.company.admin.task.dto.WeightDto;

import java.util.List;

/**
 * 任务依赖（含跨团队依赖）服务。
 */
public interface DependencyService {

    List<BizTaskDependency> listByTask(Long taskId);

    List<BizTaskDependency> listByProject(Long projectId);

    Long add(WeightDto.DependencyReq req);

    void delete(Long id);

    List<BizCrossTeamDependency> crossList(Long projectId, String status, Long toTeamId);

    Long addCross(WeightDto.CrossDependencyReq req);

    void handleCross(Long id, String status);

    void deleteCross(Long id);
}