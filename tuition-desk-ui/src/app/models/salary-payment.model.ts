export interface SalaryPayment {
  id?: number;
  teacherId: number;
  teacherName?: string;
  amountPaid: number;
  paymentDate: string;
  paymentMonth?: string;
  paymentMethod?: string;
  referenceNumber?: string | null;
  notes?: string | null;
  createdDate?: string;
  /** Only the teacher's latest payment month can be deleted. */
  deletable?: boolean;
}
