import { StaffFeatureGrant } from './auth.model';

export interface Designation {
  id?: number;
  name: string;
  description?: string | null;
  status?: string;
  staffCount?: number;
  permissions?: StaffFeatureGrant[];
}
