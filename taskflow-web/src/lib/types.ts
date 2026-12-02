// ============================================================
// Tipos de domínio — espelham a API do backend Spring Boot
// ============================================================

// "USER" é o papel de sistema padrão (User.getRole() no backend) — não
// confundir com o papel de organização (OWNER/ADMIN/MEMBER), que vem de
// outro lugar (OrganizationMember.role). Os dois compartilham este tipo
// por conveniência, mas representam conceitos diferentes.
export type UserRole = "OWNER" | "ADMIN" | "MEMBER" | "SYSTEM_ADMIN" | "USER";

export interface User {
  id: string;
  email: string;
  name: string;
  firstName: string;
  lastName: string;
  avatarUrl: string | null;
  role: UserRole;
  organizationId: string;
  createdAt: string;
}

export type OrgPlan = "FREE" | "PRO" | "ENTERPRISE";

export interface Organization {
  id: string;
  name: string;
  plan: OrgPlan;
  ownerId: string;
  createdAt: string;
}

export interface ProjectMember {
  id: string;
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  role: "MANAGER" | "MEMBER" | "VIEWER";
}

export interface Member {
  id: string;
  userId: string;
  firstName: string;
  lastName: string;
  email: string;
  role: UserRole;
  joinedAt: string;
}

export type ProjectStatus = "ACTIVE" | "ARCHIVED" | "COMPLETED";

export interface Project {
  id: string;
  name: string;
  description: string | null;
  status: ProjectStatus;
  organizationId: string;
  memberCount: number;
  taskCount: number;
  createdAt: string;
}

export type TaskStatus = "TODO" | "IN_PROGRESS" | "IN_REVIEW" | "DONE";
export type TaskPriority = "LOW" | "MEDIUM" | "HIGH" | "URGENT";

export interface Task {
  id: string;
  title: string;
  description: string | null;
  status: TaskStatus;
  priority: TaskPriority;
  assigneeId: string | null;
  projectId: string;
  organizationId: string;
  dueDate: string | null;
  position: number;
  createdAt: string;
  updatedAt: string;
  assignee: Pick<User, "id" | "name" | "avatarUrl"> | null;
}

export interface CalendarTask {
  id: string;
  title: string;
  status: TaskStatus;
  priority: TaskPriority;
  dueDate: string;
  projectId: string;
  projectName: string;
  assigneeId: string | null;
  assigneeName: string | null;
}

export interface Comment {
  id: string;
  content: string;
  taskId: string;
  authorId: string;
  authorName: string;
  createdAt: string;
}

export type NotificationType =
  | "TASK_ASSIGNED"
  | "TASK_MENTIONED"
  | "TASK_DUE_SOON"
  | "TASK_OVERDUE"
  | "TASK_COMPLETED"
  | "COMMENT_ADDED"
  | "PROJECT_INVITATION"
  | "ORGANIZATION_INVITATION"
  | "WEBHOOK_FAILED"
  | "EXPORT_READY";

export interface Notification {
  id: string;
  type: NotificationType;
  title: string;
  message: string;
  read: boolean;
  entityId: string | null;
  entityType: string | null;
  createdAt: string;
}

export type WebhookStatus = "ACTIVE" | "DISABLED" | "FAILED";

export interface Webhook {
  id: string;
  name: string;
  url: string;
  status: WebhookStatus;
  events: string[];
  organizationId: string;
  createdAt: string;
}

export type ExportStatus = "PENDING" | "PROCESSING" | "DONE" | "FAILED";
export type ExportFormat = "CSV" | "JSON" | "PDF";

export interface Export {
  id: string;
  status: ExportStatus;
  format: ExportFormat;
  fileName: string | null;
  organizationId: string;
  projectId: string;
  requestedBy: string;
  rowCount: number | null;
  createdAt: string;
  completedAt: string | null;
  expiresAt: string | null;
}

// Tipos de paginação
export interface Page<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  size: number;
  number: number;
  first: boolean;
  last: boolean;
}

// Tipos de auth
export interface LoginRequest {
  email: string;
  password: string;
}

export interface RegisterRequest {
  email: string;
  password: string;
  name: string;
  organizationName: string;
}

// Tipos de billing / assinatura
export type PlanTier = "FREE" | "PRO" | "BUSINESS";
export type SubscriptionStatus =
  | "TRIALING"
  | "ACTIVE"
  | "PAST_DUE"
  | "CANCELED"
  | "INCOMPLETE";

export interface Subscription {
  id: string;
  organizationId: string;
  plan: PlanTier;
  status: SubscriptionStatus;
  stripeCustomerId: string | null;
  stripeSubscriptionId: string | null;
  currentPeriodStart: string | null;
  currentPeriodEnd: string | null;
  trialEndsAt: string | null;
  canceledAt: string | null;
  createdAt: string;
  updatedAt: string;
}

/** Resumo do plano devolvido por GET /billing/subscription/{orgId}. */
export interface SubscriptionSummary {
  plan: PlanTier;
  planDisplayName: string;
  status: SubscriptionStatus;
  /** -1 = ilimitado */
  maxMembers: number;
  maxProjects: number;
  maxStorageBytes: number;
  currentPeriodEnd: string | null;
  trialEndsAt: string | null;
  cancelScheduledAt: string | null;
}

// Tipo genérico de resposta de erro da API
export interface ApiErrorResponse {
  message: string;
  status: number;
  timestamp: string;
}
