export interface Teacher {
  id?: number;
  fullName: string;
  contactNumber?: string | null;
  email?: string | null;
  address?: string | null;
  joinDate?: string | null;
  monthlySalary: number;
  status?: string;
}
