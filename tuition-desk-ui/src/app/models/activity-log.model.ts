export type ActivityLogScope = 'MINE' | 'ORG';

export interface ActivityLog {
  id: number;
  sessionId: string;
  tenantId?: number | null;
  entityName: string;
  entityId?: string | null;
  action: string;
  fieldName?: string | null;
  oldValue?: string | null;
  newValue?: string | null;
  createdBy?: number | null;
  actorUsername?: string | null;
  createdAt: string;
}

export interface ActivityActor {
  id: number;
  username: string;
  fullName?: string | null;
  role?: string | null;
}

export interface ActivityLogSearchParams {
  scope?: ActivityLogScope;
  from?: string | null;
  to?: string | null;
  entityName?: string | null;
  userId?: number | null;
  page?: number;
  size?: number;
}
