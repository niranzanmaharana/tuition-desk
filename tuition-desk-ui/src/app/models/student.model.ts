export interface Student {
  id?: number;
  fullName: string;
  /** Lifetime institute registration number, e.g. DCOA26S0001. */
  registrationNumber?: string | null;
  dateOfBirth?: string;
  gender?: string;
  parentName?: string;
  contactNumber?: string;
  email?: string;
  address?: string;
  classGrade?: string;
  courseId?: number | null;
  courseName?: string | null;
  courseCode?: string | null;
  monthlyFee?: number | null;
  feeType?: string | null;
  batchId?: number | null;
  batchName?: string | null;
  batchCode?: string | null;
  rollNumber?: number | null;
  enrollmentId?: number | null;
  enrolled?: boolean;
  enrolledDate?: string | null;
  registrationDate?: string;
  status?: string;
  hasPhoto?: boolean;
  /** Public path e.g. `/uploads/students/student-12.jpg`. */
  photoUrl?: string | null;
}
