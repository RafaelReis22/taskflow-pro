-- V1: Enable PostgreSQL extensions and create shared enum types
-- Executed once on first deploy

-- UUID generation
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- Full-text search
CREATE EXTENSION IF NOT EXISTS "pg_trgm";

-- Cryptographic functions (for token hashing)
CREATE EXTENSION IF NOT EXISTS "pgcrypto";

-- ==================== SHARED ENUM TYPES ====================

CREATE TYPE user_status AS ENUM (
    'PENDING_VERIFICATION',
    'ACTIVE',
    'SUSPENDED',
    'DEACTIVATED'
);

CREATE TYPE organization_plan AS ENUM (
    'FREE',
    'STARTER',
    'PROFESSIONAL',
    'ENTERPRISE'
);

CREATE TYPE organization_member_role AS ENUM (
    'OWNER',
    'ADMIN',
    'MEMBER',
    'VIEWER'
);

CREATE TYPE invitation_status AS ENUM (
    'PENDING',
    'ACCEPTED',
    'EXPIRED',
    'CANCELLED'
);

CREATE TYPE project_visibility AS ENUM (
    'PRIVATE',
    'ORGANIZATION',
    'PUBLIC'
);

CREATE TYPE project_member_role AS ENUM (
    'MANAGER',
    'MEMBER',
    'VIEWER'
);

CREATE TYPE project_status AS ENUM (
    'ACTIVE',
    'ARCHIVED',
    'COMPLETED'
);

CREATE TYPE task_status AS ENUM (
    'TODO',
    'IN_PROGRESS',
    'IN_REVIEW',
    'DONE',
    'CANCELLED'
);

CREATE TYPE task_priority AS ENUM (
    'NONE',
    'LOW',
    'MEDIUM',
    'HIGH',
    'URGENT'
);

CREATE TYPE notification_type AS ENUM (
    'TASK_ASSIGNED',
    'TASK_MENTIONED',
    'TASK_DUE_SOON',
    'TASK_OVERDUE',
    'TASK_COMPLETED',
    'COMMENT_ADDED',
    'PROJECT_INVITATION',
    'ORGANIZATION_INVITATION',
    'WEBHOOK_FAILED',
    'EXPORT_READY',
    'SYSTEM'
);

CREATE TYPE attachment_entity AS ENUM (
    'TASK',
    'COMMENT'
);

CREATE TYPE webhook_status AS ENUM (
    'ACTIVE',
    'DISABLED',
    'FAILED'
);

CREATE TYPE webhook_delivery_status AS ENUM (
    'PENDING',
    'SUCCESS',
    'FAILED',
    'RETRYING'
);

CREATE TYPE export_format AS ENUM (
    'CSV',
    'PDF'
);

CREATE TYPE export_status AS ENUM (
    'PENDING',
    'PROCESSING',
    'DONE',
    'FAILED'
);

CREATE TYPE audit_action AS ENUM (
    'LOGIN',
    'LOGOUT',
    'LOGIN_FAILED',
    'ACCOUNT_LOCKED',
    'ACCOUNT_UNLOCKED',
    'PASSWORD_CHANGED',
    'PASSWORD_RESET_REQUESTED',
    'PASSWORD_RESET_COMPLETED',
    'EMAIL_VERIFIED',
    'MFA_ENABLED',
    'MFA_DISABLED',
    'TOKEN_REFRESHED',
    'TOKEN_REVOKED',
    'REPLAY_ATTACK_DETECTED',
    'ROLE_CHANGED',
    'MEMBER_REMOVED',
    'ORGANIZATION_PLAN_CHANGED',
    'SUSPICIOUS_ACTIVITY'
);
