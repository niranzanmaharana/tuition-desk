export interface PaymentAllocationInfo {
  studentId: number;
  studentName: string;
  courseId: number;
  courseName: string;
  feeType: string;
  monthlyFee: number;
  lastPaidMonth?: string | null;
  nextPaymentMonth: string;
  /** Amount still needed to complete nextPaymentMonth. */
  openMonthRemaining?: number | null;
  previewMonths: string[];
}
