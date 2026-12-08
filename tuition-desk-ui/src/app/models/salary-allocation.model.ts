export interface SalaryAllocationInfo {
  teacherId: number;
  teacherName: string;
  monthlySalary: number;
  lastPaidMonth?: string | null;
  nextPaymentMonth: string;
  /** Amount still needed to complete nextPaymentMonth. */
  openMonthRemaining?: number | null;
  previewMonths: string[];
}
