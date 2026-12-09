export interface PaymentStatusReport {
  studentId: number;
  studentName: string;
  classGrade?: string;
  contactNumber?: string;
  paymentStatus: string;
  amountPaid: number;
  paymentMonth?: string;
}

export interface MonthlyCollectionReport {
  paymentMonth?: string;
  paymentYear?: number;
  totalCollection: number;
  paidCount: number;
  pendingCount: number;
  cashAmount?: number;
  onlineAmount?: number;
  bankTransferAmount?: number;
}

export interface PaymentSheetCell {
  month: string;
  monthLabel: string;
  status: 'PAID' | 'PARTIAL' | 'PENDING' | 'NA' | string;
  amountPaid?: number;
  joinMonth?: boolean;
}

export interface PaymentSheetRow {
  studentId: number;
  studentName: string;
  classGrade?: string;
  enrolled?: boolean;
  courseId?: number | null;
  courseName?: string | null;
  batchId?: number | null;
  batchName?: string | null;
  rollNumber?: number | null;
  joiningDate?: string | null;
  batchStartDate?: string | null;
  feeStartMonth?: string | null;
  monthlyFee?: number | null;
  cells: PaymentSheetCell[];
  outsideYearPaidCount?: number;
  outsideYearAmount?: number;
  outsideYearMonths?: string[];
}

export interface PaymentSheet {
  year: number;
  monthLabels: string[];
  rows: PaymentSheetRow[];
  paidCellCount: number;
  partialCellCount?: number;
  pendingCellCount: number;
}

export interface PaymentSheetQuery {
  year?: number;
  courseId?: number | null;
  batchId?: number | null;
  enrollmentStatus?: 'ALL' | 'ENROLLED' | 'REGISTERED' | string;
}

export interface SalarySheetRow {
  staffUserId: number;
  staffUserName: string;
  contactNumber?: string | null;
  joinDate?: string | null;
  salaryStartMonth?: string | null;
  monthlySalary?: number | null;
  cells: PaymentSheetCell[];
  outsideYearPaidCount?: number;
  outsideYearAmount?: number;
  outsideYearMonths?: string[];
}

export interface SalarySheet {
  year: number;
  monthLabels: string[];
  rows: SalarySheetRow[];
  paidCellCount: number;
  partialCellCount?: number;
  pendingCellCount: number;
}

/** Lean own-salary API: profile + paid/partial months only. */
export interface MySalaryMonth {
  month: string;
  monthLabel: string;
  status: 'PAID' | 'PARTIAL' | string;
  amountPaid?: number;
  joinMonth?: boolean;
}

export interface MySalaryReport {
  year: number;
  staffUserId: number;
  staffUserName: string;
  contactNumber?: string | null;
  joinDate?: string | null;
  salaryStartMonth?: string | null;
  monthlySalary?: number | null;
  paidMonths: MySalaryMonth[];
  outsideYearPaidCount?: number;
  outsideYearAmount?: number;
  outsideYearMonths?: string[];
}

export interface DashboardMonthSnapshot {
  month: string;
  monthLabel: string;
  newRegistrations: number;
  newEnrollments: number;
  studentsPaid: number;
  studentsPartial: number;
  studentsPending: number;
  paymentTransactions: number;
  collection: number;
  expectedFees: number;
  pendingAmount: number;
}

export interface DashboardTrend {
  current: number;
  previous: number;
  delta: number;
  percentChange: number | null;
  positiveIsGood: boolean;
}

export interface DashboardSummary {
  month: string;
  monthLabel: string;
  year: number;
  activeStudents: number;
  enrolledStudents: number;
  registeredOnlyStudents: number;
  newRegistrationsThisMonth: number;
  newEnrollmentsThisMonth: number;
  activeCourses: number;
  activeBatches: number;
  collectionThisMonth: number;
  expectedFeesThisMonth: number;
  pendingAmountThisMonth: number;
  cashAmount: number;
  onlineAmount: number;
  bankTransferAmount: number;
  studentsPaid: number;
  studentsPartial: number;
  studentsPending: number;
  paymentTransactions: number;
  previousMonth?: DashboardMonthSnapshot;
  collectionTrend?: DashboardTrend;
  pendingAmountTrend?: DashboardTrend;
  expectedFeesTrend?: DashboardTrend;
  registrationsTrend?: DashboardTrend;
  enrollmentsTrend?: DashboardTrend;
  studentsPaidTrend?: DashboardTrend;
  studentsPartialTrend?: DashboardTrend;
  studentsPendingTrend?: DashboardTrend;
  paymentTransactionsTrend?: DashboardTrend;
}
