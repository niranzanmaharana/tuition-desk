import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { API_ORIGIN } from '../core/api-base';
import { LIST_PAGE_SIZE, PageResponse } from '../models/page.model';
import { SalaryAllocationInfo } from '../models/salary-allocation.model';
import { SalaryPayment } from '../models/salary-payment.model';

export interface SalaryPaymentSearchParams {
  page?: number;
  size?: number;
  teacherName?: string | null;
  referenceNumber?: string | null;
  paymentMonth?: string | null;
  paidFrom?: string | null;
  paidTo?: string | null;
}

@Injectable({
  providedIn: 'root'
})
export class SalaryPaymentService {
  private apiUrl = `${API_ORIGIN}/api/salaries`;

  constructor(private http: HttpClient) {}

  recordPayment(payment: SalaryPayment): Observable<SalaryPayment[]> {
    return this.http.post<SalaryPayment[]>(this.apiUrl, payment);
  }

  getAllocationInfo(teacherId: number, amount?: number | null): Observable<SalaryAllocationInfo> {
    let params = new HttpParams();
    if (amount != null && amount > 0) {
      params = params.set('amount', String(amount));
    }
    return this.http.get<SalaryAllocationInfo>(`${this.apiUrl}/allocation/${teacherId}`, { params });
  }

  searchPayments(params: SalaryPaymentSearchParams = {}): Observable<PageResponse<SalaryPayment>> {
    let httpParams = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? LIST_PAGE_SIZE));

    if (params.teacherName?.trim()) {
      httpParams = httpParams.set('teacherName', params.teacherName.trim());
    }
    if (params.referenceNumber?.trim()) {
      httpParams = httpParams.set('referenceNumber', params.referenceNumber.trim());
    }
    if (params.paymentMonth?.trim()) {
      httpParams = httpParams.set('paymentMonth', params.paymentMonth.trim());
    }
    if (params.paidFrom) {
      httpParams = httpParams.set('paidFrom', params.paidFrom);
    }
    if (params.paidTo) {
      httpParams = httpParams.set('paidTo', params.paidTo);
    }

    return this.http.get<PageResponse<SalaryPayment>>(this.apiUrl, { params: httpParams });
  }

  getAllPayments(): Observable<SalaryPayment[]> {
    return this.http.get<SalaryPayment[]>(this.apiUrl);
  }

  getPaymentsByTeacherId(teacherId: number): Observable<SalaryPayment[]> {
    return this.http.get<SalaryPayment[]>(`${this.apiUrl}/teacher/${teacherId}`);
  }

  getPaymentById(id: number): Observable<SalaryPayment> {
    return this.http.get<SalaryPayment>(`${this.apiUrl}/${id}`);
  }

  updatePayment(id: number, payment: SalaryPayment): Observable<SalaryPayment> {
    return this.http.put<SalaryPayment>(`${this.apiUrl}/${id}`, payment);
  }

  deletePayment(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }
}
