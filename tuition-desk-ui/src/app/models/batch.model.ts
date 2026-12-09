export interface Batch {
  id?: number;
  courseId: number;
  courseName?: string;
  courseCode?: string | null;
  name: string;
  code?: string | null;
  schedule?: string | null;
  startDate?: string | null;
  endDate?: string | null;
  capacity?: number | null;
  status?: string;
  createdAt?: string;
}
