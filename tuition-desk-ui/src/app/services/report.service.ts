import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import {
  PaymentStatusReport,
  MonthlyCollectionReport,
  PaymentSheet,
  PaymentSheetQuery,
  DashboardSummary,
  MySalaryReport,
  SalarySheet
} from '../models/report.model';
import { FeePayment } from '../models/fee-payment.model';

@Injectable({
  providedIn: 'root'
})
export class ReportService {
  private apiUrl = `${API_ORIGIN}/api/reports`;

  constructor(private http: HttpClient) { }

  getDashboardSummary(month?: string): Observable<DashboardSummary> {
    let params = new HttpParams();
    if (month) {
      params = params.set('month', month);
    }
    return this.http.get<DashboardSummary>(`${this.apiUrl}/dashboard`, { params });
  }

  getPaymentSheet(query: PaymentSheetQuery | number = {}): Observable<PaymentSheet> {
    const filters: PaymentSheetQuery =
      typeof query === 'number' ? { year: query } : query ?? {};

    let params = new HttpParams();
    if (filters.year != null) {
      params = params.set('year', String(filters.year));
    }
    if (filters.courseId != null) {
      params = params.set('courseId', String(filters.courseId));
    }
    if (filters.batchId != null) {
      params = params.set('batchId', String(filters.batchId));
    }
    if (filters.enrollmentStatus) {
      params = params.set('enrollmentStatus', filters.enrollmentStatus);
    }
    return this.http.get<PaymentSheet>(`${this.apiUrl}/payment-sheet`, { params });
  }

  getSalarySheet(year?: number): Observable<SalarySheet> {
    let params = new HttpParams();
    if (year != null) {
      params = params.set('year', String(year));
    }
    return this.http.get<SalarySheet>(`${this.apiUrl}/salary-sheet`, { params });
  }

  getMySalarySheet(year?: number): Observable<MySalaryReport> {
    let params = new HttpParams();
    if (year != null) {
      params = params.set('year', String(year));
    }
    return this.http.get<MySalaryReport>(`${this.apiUrl}/my-salary-sheet`, { params });
  }

  getPaymentStatusReport(month?: string, year?: number): Observable<PaymentStatusReport[]> {
    let params = new HttpParams();
    if (month) params = params.set('month', month);
    if (year) params = params.set('year', year.toString());
    return this.http.get<PaymentStatusReport[]>(`${this.apiUrl}/payment-status`, { params });
  }

  getMonthlyCollectionReport(month?: string, year?: number): Observable<MonthlyCollectionReport> {
    let params = new HttpParams();
    if (month) params = params.set('month', month);
    if (year) params = params.set('year', year.toString());
    return this.http.get<MonthlyCollectionReport>(`${this.apiUrl}/monthly-collection`, { params });
  }

  getStudentHistory(studentId: number): Observable<FeePayment[]> {
    return this.http.get<FeePayment[]>(`${this.apiUrl}/student-history/${studentId}`);
  }

  getFinancialSummary(startDate: string, endDate: string): Observable<MonthlyCollectionReport> {
    let params = new HttpParams();
    params = params.set('startDate', startDate);
    params = params.set('endDate', endDate);
    return this.http.get<MonthlyCollectionReport>(`${this.apiUrl}/financial-summary`, { params });
  }
}
