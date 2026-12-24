import { Tag } from 'antd';
import type { ReactNode } from 'react';

export interface OptionItem {
  value: string;
  label: string;
  color?: string;
}

export function renderTag(options: OptionItem[], value?: string): ReactNode {
  const found = options.find((item) => item.value === value);
  if (!found) {
    return value ? <Tag>{value}</Tag> : '-';
  }
  return <Tag color={found.color}>{found.label}</Tag>;
}

export const PROJECT_STATUS_OPTIONS: OptionItem[] = [
  { value: 'PLANNING', label: '规划中', color: 'default' },
  { value: 'ACTIVE', label: '进行中', color: 'processing' },
  { value: 'PAUSED', label: '已暂停', color: 'warning' },
  { value: 'COMPLETED', label: '已完成', color: 'success' },
];

export const PROJECT_ROLE_OPTIONS: OptionItem[] = [
  { value: 'MANAGER', label: '项目经理', color: 'blue' },
  { value: 'MEMBER', label: '项目成员', color: 'default' },
];

export const MILESTONE_STATUS_OPTIONS: OptionItem[] = [
  { value: 'PENDING', label: '未开始', color: 'default' },
  { value: 'IN_PROGRESS', label: '进行中', color: 'processing' },
  { value: 'COMPLETED', label: '已完成', color: 'success' },
  { value: 'DELAYED', label: '已延期', color: 'error' },
];

export const ITERATION_STATUS_OPTIONS: OptionItem[] = [
  { value: 'planning', label: '规划中', color: 'default' },
  { value: 'ongoing', label: '进行中', color: 'processing' },
  { value: 'ended', label: '已结案', color: 'success' },
];

export const TASK_STATUS_MAP: OptionItem[] = [
  { value: 'TODO', label: '待办', color: 'default' },
  { value: 'IN_PROGRESS', label: '进行中', color: 'processing' },
  { value: 'TESTING', label: '测试中', color: 'warning' },
  { value: 'DONE', label: '已完成', color: 'success' },
];

export const TASK_PRIORITY_MAP: OptionItem[] = [
  { value: 'URGENT', label: '紧急', color: 'red' },
  { value: 'HIGH', label: '高', color: 'orange' },
  { value: 'MEDIUM', label: '中', color: 'blue' },
  { value: 'LOW', label: '低', color: 'default' },
];

export const FEEDBACK_TRACK_OPTIONS: OptionItem[] = [
  { value: '未处理', label: '未处理', color: 'red' },
  { value: '处理中', label: '处理中', color: 'processing' },
  { value: '已完成', label: '已完成', color: 'success' },
  { value: '已上线', label: '已上线', color: 'purple' },
];

export const FEEDBACK_TYPE_OPTIONS: OptionItem[] = [
  { value: 'BUG', label: '缺陷', color: 'error' },
  { value: 'REQ', label: '需求', color: 'blue' },
];

export const DOC_STATUS_OPTIONS: OptionItem[] = [
  { value: '0', label: '草稿', color: 'default' },
  { value: '1', label: '已发布', color: 'success' },
  { value: '2', label: '已归档', color: 'warning' },
];

export const REVIEW_STATUS_OPTIONS: OptionItem[] = [
  { value: 'PENDING', label: '待审核', color: 'default' },
  { value: 'APPROVED', label: '已通过', color: 'success' },
  { value: 'REJECTED', label: '已驳回', color: 'error' },
];

export const WEEKLY_STATUS_MAP: OptionItem[] = [
  { value: 'DRAFT', label: '草稿', color: 'default' },
  { value: 'SUBMITTED', label: '已提交', color: 'processing' },
  { value: 'APPROVED', label: '已通过', color: 'success' },
  { value: 'REJECTED', label: '已驳回', color: 'error' },
];

export const RESERVATION_STATUS_OPTIONS: OptionItem[] = [
  { value: 'CONFIRMED', label: '已预约', color: 'processing' },
  { value: 'IN_PROGRESS', label: '进行中', color: 'success' },
  { value: 'COMPLETED', label: '已完成', color: 'default' },
  { value: 'CANCELLED', label: '已取消', color: 'error' },
];

export const ROOM_STATUS_OPTIONS: OptionItem[] = [
  { value: 'ACTIVE', label: '启用', color: 'success' },
  { value: 'INACTIVE', label: '停用', color: 'default' },
];

export const DEPENDENCY_TYPE_OPTIONS: OptionItem[] = [
  { value: 'FS', label: '完成-开始', color: 'blue' },
  { value: 'SS', label: '开始-开始', color: 'purple' },
  { value: 'FF', label: '完成-完成', color: 'orange' },
];

export const CROSS_STATUS_OPTIONS: OptionItem[] = [
  { value: 'PENDING', label: '待确认', color: 'warning' },
  { value: 'CONFIRMED', label: '已确认', color: 'success' },
  { value: 'REJECTED', label: '已拒绝', color: 'error' },
];

/** 取字符串前 10 位日期 */
export const shortDate = (value?: string) => (value ? value.slice(0, 10) : '-');
/** 取 HH:mm */
export const shortTime = (value?: string) => (value && value.length >= 16 ? value.slice(11, 16) : value ?? '-');
/** 数字保留一位小数 */
export const fmtNum = (value?: number | null, digits = 1) =>
  value == null ? '-' : Number(value).toFixed(digits);