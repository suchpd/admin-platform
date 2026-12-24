import { del, download, get, post, put, upload } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';

export interface PmDocument {
  id: number;
  name: string;
  description?: string;
  projectId: number;
  category?: string;
  filePath?: string;
  fileSize?: number;
  fileType?: string;
  storageType?: string;
  securityLevel?: string;
  currentVersion: number;
  uploaderId?: number;
  status: number;
  reviewStatus: string;
  reviewComment?: string;
  reviewerId?: number;
  reviewedAt?: string;
  createTime?: string;
}

export interface DocumentVersion {
  id: number;
  documentId: number;
  version: number;
  note?: string;
  filePath: string;
  fileSize: number;
  fileType?: string;
  storageType?: string;
  uploaderId?: number;
  createTime?: string;
}

export interface DocumentSaveReq {
  name: string;
  description?: string;
  projectId: number;
  category?: string;
  securityLevel?: string;
}

export const DOC_CATEGORY_OPTIONS = [
  { value: 'DESIGN', label: '设计文档' },
  { value: 'REQUIREMENT', label: '需求文档' },
  { value: 'TEST', label: '测试文档' },
  { value: 'OPERATION', label: '运维手册' },
  { value: 'OTHER', label: '其他' },
];

export const pageDocuments = (params: PageQuery & { projectId?: number; name?: string; category?: string; status?: number; reviewStatus?: string }) =>
  get<PageResult<PmDocument>>('/pm/documents/page', params);
export const getDocument = (id: number) => get<PmDocument>(`/pm/documents/${id}`);
export const createDocument = (data: DocumentSaveReq) => post<number>('/pm/documents', data);
export const updateDocument = (id: number, data: DocumentSaveReq) => put<void>(`/pm/documents/${id}`, data);
export const removeDocument = (id: number) => del<void>(`/pm/documents/${id}`);
export const uploadDocumentVersion = (id: number, file: File, note?: string) => {
  const form = new FormData();
  form.append('file', file);
  if (note) form.append('note', note);
  return upload<DocumentVersion>(`/pm/documents/${id}/versions`, form);
};
export const listDocumentVersions = (id: number) => get<DocumentVersion[]>(`/pm/documents/${id}/versions`);
export const restoreDocumentVersion = (id: number, versionId: number) =>
  post<DocumentVersion>(`/pm/documents/${id}/versions/${versionId}/restore`);
export const downloadDocument = (id: number, version?: number) =>
  download(`/pm/documents/${id}/download`, version ? { version } : undefined, 'document');
export const publishDocument = (id: number) => put<void>(`/pm/documents/${id}/publish`, {});
export const archiveDocument = (id: number) => put<void>(`/pm/documents/${id}/archive`, {});
export const reviewDocument = (id: number, reviewStatus: string, reviewComment?: string) =>
  put<void>(`/pm/documents/${id}/review`, { reviewStatus, reviewComment });