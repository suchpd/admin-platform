import { del, get, post, put } from '@/utils/request';
import type { PageQuery, PageResult } from '@/types';

export interface KnowledgeCategory {
  id: number;
  name: string;
  parentId?: number;
  sortOrder?: number;
  description?: string;
  articleCount?: number;
  createTime?: string;
}

export interface KnowledgeArticle {
  id: number;
  categoryId: number;
  categoryName?: string;
  title: string;
  content: string;
  tags?: string;
  status: number;
  viewCount?: number;
  likeCount?: number;
  authorId?: number;
  authorName?: string;
  createTime?: string;
  updateTime?: string;
}

export const listCategories = () => get<KnowledgeCategory[]>('/pm/knowledge/categories');
export const createCategory = (data: Partial<KnowledgeCategory>) => post<number>('/pm/knowledge/categories', data);
export const updateCategory = (id: number, data: Partial<KnowledgeCategory>) => put<void>(`/pm/knowledge/categories/${id}`, data);
export const deleteCategory = (id: number) => del<void>(`/pm/knowledge/categories/${id}`);

export const pageArticles = (params: PageQuery & { categoryId?: number; keyword?: string; status?: number }) =>
  get<PageResult<KnowledgeArticle>>('/pm/knowledge/articles/page', params);
export const getArticle = (id: number) => get<KnowledgeArticle>(`/pm/knowledge/articles/${id}`);
export const createArticle = (data: Partial<KnowledgeArticle>) => post<number>('/pm/knowledge/articles', data);
export const updateArticle = (id: number, data: Partial<KnowledgeArticle>) => put<void>(`/pm/knowledge/articles/${id}`, data);
export const deleteArticle = (id: number) => del<void>(`/pm/knowledge/articles/${id}`);
export const likeArticle = (id: number) => post<void>(`/pm/knowledge/articles/${id}/like`);