export interface SalaryPayment {
  id?: number;
  staffUserId: number;
  staffUserName?: string;
  amountPaid: number;
  paymentDate: string;
  paymentMonth?: string;
  paymentMethod?: string;
  referenceNumber?: string | null;
  notes?: string | null;
  createdDate?: string;
  /** Only the staff member's latest payment month can be deleted. */
  deletable?: boolean;
}
