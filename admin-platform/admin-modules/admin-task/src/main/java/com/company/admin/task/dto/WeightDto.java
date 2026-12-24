package com.company.admin.task.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

/**
 * 权重配置 / 依赖 DTO。
 */
public class WeightDto {

    @Data
    public static class WeightConfigItem {
        private Long id;
        private String configType;
        private String configKey;
        private String configValue;
        private String configLevel;
        private Long targetId;
        private String description;
    }

    @Data
    public static class DependencyReq {
        @NotNull(message = "任务不能为空")
        private Long taskId;
        @NotNull(message = "前置任务不能为空")
        private Long predecessorId;
        private String type;
    }

    @Data
    public static class CrossDependencyReq {
        @NotNull(message = "项目不能为空")
        private Long projectId;
        @NotNull(message = "任务不能为空")
        private Long taskId;
        @NotNull(message = "来源团队不能为空")
        private Long fromTeamId;
        @NotNull(message = "目标团队不能为空")
        private Long toTeamId;
        private String description;
        @NotBlank(message = "状态不能为空")
        private String status;
    }
}