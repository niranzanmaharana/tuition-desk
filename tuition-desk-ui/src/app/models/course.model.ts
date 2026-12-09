import { Subject } from './subject.model';

export type FeeType = 'MONTHLY' | 'YEARLY';

export interface Course {
  id?: number;
  name: string;
  code?: string | null;
  description?: string | null;
  classGrade?: string | null;
  subjectIds?: number[];
  subjects?: Subject[];
  feeType: FeeType;
  feeAmount: number;
  durationMonths?: number | null;
  status?: string;
  createdAt?: string;
  batchCount?: number;
}
