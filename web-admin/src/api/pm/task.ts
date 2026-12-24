import { del, download, get, post, put, upload } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';
import type { ProjectModule } from './project';

export interface PmTask {
  id: number;
  projectId: number;
  iterationId?: number;
  milestoneId?: number;
  moduleId?: number;
  phase?: string;
  parentId?: number;
  title: string;
  description?: string;
  assigneeId?: number;
  teamId?: number;
  priority: string;
  status: string;
  weight?: number;
  progress?: number;
  estimatedHours?: number;
  actualHours?: number;
  startDate?: string;
  dueDate?: string;
  completedAt?: string;
  progressUpdatedAt?: string;
  createTime?: string;
  assigneeName?: string;
  projectName?: string;
  iterationName?: string;
  moduleName?: string;
  teamName?: string;
  parentTitle?: string;
  plannedProgress?: number;
}

export interface TaskQuery extends PageQuery {
  projectId?: number;
  iterationId?: number;
  milestoneId?: number;
  moduleId?: number;
  status?: string;
  priority?: string;
  assigneeId?: number;
  teamId?: number;
  keyword?: string;
  unassigned?: boolean;
  notDone?: boolean;
}

export interface TaskSaveReq {
  projectId: number;
  iterationId?: number | null;
  milestoneId?: number | null;
  moduleId?: number | null;
  phase?: string;
  parentId?: number | null;
  title: string;
  description?: string;
  assigneeId?: number | null;
  teamId?: number | null;
  priority?: string;
  status?: string;
  estimatedHours?: number | null;
  actualHours?: number | null;
  startDate?: string | null;
  dueDate?: string | null;
  progress?: number;
}

export interface TaskLog {
  id: number;
  taskId: number;
  userId?: number;
  userName?: string;
  action: string;
  detail?: string;
  createTime?: string;
}

export interface TaskComment {
  id: number;
  taskId: number;
  userId?: number;
  userName?: string;
  content: string;
  createTime?: string;
}

export interface ProgressLog {
  id: number;
  taskId: number;
  userName?: string;
  oldProgress?: number;
  newProgress?: number;
  remark?: string;
  createTime?: string;
}

export interface GanttRow {
  id: number;
  title: string;
  parentId?: number;
  status: string;
  priority: string;
  progress?: number;
  startDate?: string;
  dueDate?: string;
  assigneeName?: string;
  dependencies?: number[];
  children?: GanttRow[];
}

export interface StatRow {
  key: string;
  name: string;
  taskCount: number;
  completedCount: number;
  totalHours: number;
  completedHours: number;
  weightedProgress: number;
  countProgress: number;
}

// ===== 任务 =====
export const pageTasks = (params: TaskQuery) => get<PageResult<PmTask>>('/pm/tasks/page', params);
export const myTasks = (params: TaskQuery) => get<PageResult<PmTask>>('/pm/tasks/my', params);
export const getTask = (id: number) => get<PmTask>(`/pm/tasks/${id}`);
export const createTask = (data: TaskSaveReq) => post<number>('/pm/tasks', data);
export const updateTask = (id: number, data: TaskSaveReq) => put<void>(`/pm/tasks/${id}`, data);
export const deleteTask = (id: number) => del<void>(`/pm/tasks/${id}`);
export const changeTaskStatus = (id: number, status: string) => put<void>(`/pm/tasks/${id}/status`, { status });
export const changeTaskProgress = (id: number, progress: number, remark?: string) =>
  put<void>(`/pm/tasks/${id}/progress`, { progress, remark });
export const assignTask = (id: number, assigneeId?: number | null) =>
  put<void>(`/pm/tasks/${id}/assign`, { assigneeId });
export const batchTasks = (data: { ids: number[]; action: string; value?: string; longValue?: number | null; decimalValue?: number }) =>
  put<void>('/pm/tasks/batch', data);
export const listComments = (id: number) => get<TaskComment[]>(`/pm/tasks/${id}/comments`);
export const addComment = (id: number, content: string) => post<void>(`/pm/tasks/${id}/comments`, { content });
export const deleteComment = (commentId: number) => del<void>(`/pm/tasks/comments/${commentId}`);
export const listTaskLogs = (id: number) => get<TaskLog[]>(`/pm/tasks/${id}/logs`);
export const listProgressLogs = (id: number) => get<ProgressLog[]>(`/pm/tasks/${id}/progress-logs`);
export const ganttData = (projectId: number) => get<GanttRow[]>('/pm/tasks/gantt', { projectId });
export const taskStatistics = (params: { dimension: string; projectId?: number; iterationId?: number; teamId?: number }) =>
  get<{ dimension: string; rows: StatRow[] }>('/pm/task-statistics', params);
export const importTasks = (file: File, projectId: number) => {
  const form = new FormData();
  form.append('file', file);
  return upload<{ success: number; failed: number; errors: string[] }>('/pm/tasks/import', form, { projectId });
};
export const downloadTaskTemplate = () => download('/pm/tasks/import-template', undefined, '任务导入模板.xlsx');

export const TASK_STATUS_OPTIONS = [
  { value: 'TODO', label: '待办', color: 'default' },
  { value: 'IN_PROGRESS', label: '进行中', color: 'processing' },
  { value: 'TESTING', label: '测试中', color: 'warning' },
  { value: 'DONE', label: '已完成', color: 'success' },
];
export const TASK_PRIORITY_OPTIONS = [
  { value: 'URGENT', label: '紧急', color: 'red' },
  { value: 'HIGH', label: '高', color: 'orange' },
  { value: 'MEDIUM', label: '中', color: 'blue' },
  { value: 'LOW', label: '低', color: 'default' },
];

// ===== 迭代 =====
export interface PmIteration {
  id: number;
  projectId: number;
  name: string;
  description?: string;
  startDate?: string;
  endDate?: string;
  status: string;
  prevIterId?: number;
  nextIterId?: number;
  startTime?: string;
  endTime?: string;
  closedBy?: string;
  closedAt?: string;
}

export interface IterationMetrics {
  iterationId: number;
  name?: string;
  status?: string;
  projectId?: number;
  startDate?: string;
  endDate?: string;
  taskScope?: string;
  totalTasks?: number;
  completedTasks?: number;
  remainingTasks?: number;
  countProgress?: number;
  weightedProgress?: number;
  plannedProgress?: number;
  deviation?: number;
  baselineProgress?: number;
  actualProgress?: number;
  currentProgress?: number;
  predictedProgress?: number;
  completionRate?: number;
}

export interface ProgressSnapshot {
  id: number;
  iterationId: number;
  snapshotType: string;
  dimensionType: string;
  dimensionValue?: string;
  parentDimension?: string;
  startProgress?: number;
  endProgress?: number;
  plannedProgress?: number;
  actualProgress?: number;
  taskCount?: number;
  completedCount?: number;
  estimatedHours?: number;
  actualHours?: number;
  countProgress?: number;
  taskId?: number;
  baselineProgress?: number;
}

export interface IterationReportDetail {
  metrics: IterationMetrics;
  dimensions: ProgressSnapshot[];
  baselineTasks: Array<Record<string, unknown>>;
  closeTasks: Array<Record<string, unknown>>;
}

export const pageIterations = (params: PageQuery & { projectId?: number; name?: string; status?: string }) =>
  get<PageResult<PmIteration>>('/pm/iterations/page', params);
export const allIterations = (params?: { projectId?: number; status?: string }) =>
  get<PmIteration[]>('/pm/iterations/all', params);
export const getIteration = (id: number) => get<PmIteration>(`/pm/iterations/${id}`);
export const createIteration = (data: Partial<PmIteration>) => post<number>('/pm/iterations', data);
export const updateIteration = (id: number, data: Partial<PmIteration>) => put<void>(`/pm/iterations/${id}`, data);
export const deleteIteration = (id: number) => del<void>(`/pm/iterations/${id}`);
export const createNextIteration = (id: number, data: Partial<PmIteration>) => post<number>(`/pm/iterations/${id}/next`, data);
export const publishIteration = (id: number) => post<number>(`/pm/iterations/${id}/publish`);
export const closeIteration = (id: number) => post<void>(`/pm/iterations/${id}/close`);
export const revokeIteration = (id: number) => post<void>(`/pm/iterations/${id}/revoke`);
export const iterationTasks = (id: number, scope?: string) => get<PmTask[]>(`/pm/iterations/${id}/tasks`, { scope });
export const bindIterationTask = (data: { taskId: number; iterationId: number; plannedProgress?: number }) =>
  post<void>('/pm/iterations/bind', data);
export const unbindTask = (taskId: number) => del<void>(`/pm/iterations/unbind/${taskId}`);
export const removeIterationTask = (iterationId: number, taskId: number) =>
  del<void>(`/pm/iterations/${iterationId}/tasks/${taskId}`);
export const addFromIteration = (targetId: number, data: { sourceIterationId: number; taskIds?: number[] }) =>
  post<number>(`/pm/iterations/${targetId}/add-from-iteration`, data);
export const carryOver = (data: { fromIterationId: number; toIterationId: number }) =>
  post<number>('/pm/iterations/carry-over', data);
export const updateIterationProgress = (id: number, items: Array<{ taskId: number; progress: number }>) =>
  put<void>(`/pm/iterations/${id}/progress`, { items });
export const iterationCurrent = (id: number) => get<IterationMetrics>(`/pm/iterations/${id}/current`);
export const iterationPredicted = (id: number) => get<IterationMetrics>(`/pm/iterations/${id}/predicted`);
export const iterationMetrics = (id: number) => get<IterationMetrics>(`/pm/iterations/${id}/metrics`);
export const iterationReports = (projectId?: number) => get<IterationMetrics[]>('/pm/iterations/reports', { projectId });
export const iterationReport = (id: number) => get<IterationReportDetail>(`/pm/iterations/${id}/report`);
export const iterationSnapshots = (id: number, params?: { snapshotType?: string; dimensionType?: string }) =>
  get<ProgressSnapshot[]>(`/pm/iterations/${id}/snapshots`, params);
export const iterationBaseline = (id: number) => get<Array<Record<string, unknown>>>(`/pm/iterations/${id}/baseline`);
export const iterationCloseSnapshot = (id: number) => get<Array<Record<string, unknown>>>(`/pm/iterations/${id}/close-snapshot`);
export const exportIterationReport = (id: number) => download(`/pm/iterations/${id}/report/export`, undefined, `迭代报告_${id}.xlsx`);

// ===== 权重配置 =====
export interface WeightConfigItem {
  id?: number;
  configType: string;
  configKey: string;
  configValue: string;
  configLevel?: string;
  targetId?: number;
  description?: string;
}
export const getWeightConfigs = () => get<Record<string, WeightConfigItem[]>>('/pm/weight-configs');
export const saveWeightConfigs = (items: WeightConfigItem[]) => put<void>('/pm/weight-configs', items);

// ===== 依赖 =====
export interface TaskDependency {
  id: number;
  taskId: number;
  predecessorId: number;
  type: string;
  taskTitle?: string;
  predecessorTitle?: string;
  taskStatus?: string;
  predecessorStatus?: string;
}
export interface CrossDependency {
  id: number;
  projectId: number;
  taskId: number;
  fromTeamId: number;
  toTeamId: number;
  description?: string;
  status: string;
  handledBy?: string;
  handledAt?: string;
  taskTitle?: string;
  fromTeamName?: string;
  toTeamName?: string;
  createTime?: string;
}
export const listDependencies = (params: { taskId?: number; projectId?: number }) =>
  get<TaskDependency[]>('/pm/dependencies', params);
export const addDependency = (data: { taskId: number; predecessorId: number; type?: string }) =>
  post<number>('/pm/dependencies', data);
export const deleteDependency = (id: number) => del<void>(`/pm/dependencies/${id}`);
export const listCrossDependencies = (params: { projectId?: number; status?: string; toTeamId?: number }) =>
  get<CrossDependency[]>('/pm/dependencies/cross', params);
export const addCrossDependency = (data: { projectId: number; taskId: number; fromTeamId: number; toTeamId: number; description?: string }) =>
  post<number>('/pm/dependencies/cross', data);
export const handleCrossDependency = (id: number, status: string) =>
  put<void>(`/pm/dependencies/cross/${id}/handle?status=${status}`, {});
export const deleteCrossDependency = (id: number) => del<void>(`/pm/dependencies/cross/${id}`);

export type { ProjectModule };