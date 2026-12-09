export interface StudentBulkRowResult {
  rowNumber: number;
  fullName?: string | null;
  dateOfBirth?: string | null;
  gender?: string | null;
  parentName?: string | null;
  contactNumber?: string | null;
  email?: string | null;
  address?: string | null;
  classGrade?: string | null;
  registrationDate?: string | null;
  status: 'SUCCESS' | 'FAILED' | string;
  exception?: string | null;
  studentId?: number | null;
}

export interface StudentBulkUploadResponse {
  totalRows: number;
  successCount: number;
  failedCount: number;
  rows: StudentBulkRowResult[];
}
