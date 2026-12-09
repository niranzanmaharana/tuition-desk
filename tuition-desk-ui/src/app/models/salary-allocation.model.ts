export interface SalaryAllocationInfo {
  staffUserId: number;
  staffUserName: string;
  monthlySalary: number;
  lastPaidMonth: string | null;
  nextPaymentMonth: string;
  openMonthRemaining: number;
  previewMonths: string[];
}
