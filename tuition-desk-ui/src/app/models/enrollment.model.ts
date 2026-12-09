export interface Enrollment {
  id?: number;
  studentId: number;
  studentName?: string;
  courseId: number;
  courseName?: string;
  courseCode?: string | null;
  batchId: number;
  batchName?: string;
  batchCode?: string | null;
  rollNumber?: number | null;
  monthlyFee?: number;
  feeType?: string;
  enrolledDate?: string;
  status?: string;
  createdAt?: string;
}

export interface BulkEnrollmentRequest {
  studentIds: number[];
  courseId: number;
  batchId: number;
  enrolledDate?: string | null;
}

export interface BulkEnrollmentFailure {
  studentId: number;
  studentName?: string | null;
  message: string;
}

export interface BulkEnrollmentResult {
  enrolled: Enrollment[];
  failures: BulkEnrollmentFailure[];
}
