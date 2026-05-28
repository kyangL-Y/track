// API 类型定义
export interface ApiResponse<T = any> {
  code: number
  message: string
  data: T
}

export interface PaginatedResponse<T> {
  records: T[]
  total: number
  size: number
  current: number
  pages: number
}

// 用户相关类型
export interface User {
  id: number
  username: string
  email: string
  nickname?: string
  avatar?: string
  roles: string[]
  createdAt: string
  updatedAt: string
}

export interface LoginRequest {
  username: string
  password: string
}

export interface RegisterRequest {
  username: string
  password: string
  email: string
  nickname?: string
}

// 文档相关类型
export interface Document {
  id: number
  title: string
  content: string
  type: 'markdown' | 'rich_text'
  status: 'draft' | 'published' | 'archived'
  authorId: number
  author?: User
  projectId?: number
  tags: string[]
  createdAt: string
  updatedAt: string
}

export interface DocumentBlock {
  id: number
  documentId: number
  type: string
  content: any
  position: number
  createdAt: string
  updatedAt: string
}

// 项目相关类型
export interface Project {
  id: number
  name: string
  description?: string
  status: 'planning' | 'active' | 'completed' | 'cancelled'
  priority: 'low' | 'medium' | 'high' | 'urgent'
  startDate?: string
  endDate?: string
  ownerId: number
  owner?: User
  members: User[]
  progress: number
  createdAt: string
  updatedAt: string
}

// 任务相关类型
export interface Task {
  id: number
  title: string
  description?: string
  status: 'todo' | 'in_progress' | 'review' | 'done'
  priority: 'low' | 'medium' | 'high' | 'urgent'
  assigneeId?: number
  assignee?: User
  projectId?: number
  project?: Project
  dueDate?: string
  estimatedHours?: number
  actualHours?: number
  tags: string[]
  createdAt: string
  updatedAt: string
}

// 客户相关类型
export interface Client {
  id: number
  name: string
  email?: string
  phone?: string
  company?: string
  industry?: string
  status: 'active' | 'inactive' | 'potential'
  source: string
  assignedTo?: number
  assignee?: User
  createdAt: string
  updatedAt: string
}

// AI相关类型
export interface AiChatMessage {
  role: 'user' | 'assistant'
  content: string
  timestamp: string
}

export interface AiChatRequest {
  message: string
  sessionId?: string
  context?: string
}

export interface AiChatResponse {
  response: string
  sessionId: string
  suggestions?: string[]
  actions?: AiAction[]
}

export interface AiAction {
  action: string
  args: Record<string, any>
  description: string
  riskLevel: 'low' | 'medium' | 'high'
}

// Smart Table相关类型
export interface SmartTable {
  id: number
  name: string
  description?: string
  schema: SmartTableSchema
  projectId?: number
  createdBy: number
  createdAt: string
  updatedAt: string
}

export interface SmartTableSchema {
  fields: SmartTableField[]
  views: SmartTableView[]
}

export interface SmartTableField {
  id: string
  name: string
  type: 'text' | 'number' | 'date' | 'select' | 'multiselect' | 'boolean' | 'file' | 'user' | 'formula'
  required: boolean
  options?: string[]
  formula?: string
}

export interface SmartTableView {
  id: string
  name: string
  type: 'grid' | 'kanban' | 'calendar' | 'gallery'
  filters: any[]
  sorts: any[]
  groupBy?: string
}

export interface SmartTableRecord {
  id: number
  tableId: number
  data: Record<string, any>
  createdBy: number
  createdAt: string
  updatedAt: string
}