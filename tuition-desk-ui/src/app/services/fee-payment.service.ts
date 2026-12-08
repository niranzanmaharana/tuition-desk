import { Injectable } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable, from, of } from 'rxjs';
import { concatMap, delay, last, map, tap } from 'rxjs/operators';
import { API_ORIGIN } from '../core/api-base';
import { FeePayment } from '../models/fee-payment.model';
import { LIST_PAGE_SIZE, PageResponse } from '../models/page.model';
import { PaymentAllocationInfo } from '../models/payment-allocation.model';
import { receiptFilename, saveBlob } from '../shared/download';

export interface FeePaymentSearchParams {
  page?: number;
  size?: number;
  studentName?: string | null;
  receiptNumber?: string | null;
  paymentMonth?: string | null;
  paidFrom?: string | null;
  paidTo?: string | null;
}

@Injectable({
  providedIn: 'root'
})
export class FeePaymentService {
  private apiUrl = `${API_ORIGIN}/api/fees`;

  constructor(private http: HttpClient) { }

  recordPayment(payment: FeePayment): Observable<FeePayment[]> {
    return this.http.post<FeePayment[]>(this.apiUrl, payment);
  }

  getAllocationInfo(studentId: number, amount?: number | null): Observable<PaymentAllocationInfo> {
    let params = new HttpParams();
    if (amount != null && amount > 0) {
      params = params.set('amount', String(amount));
    }
    return this.http.get<PaymentAllocationInfo>(`${this.apiUrl}/allocation/${studentId}`, { params });
  }

  searchPayments(params: FeePaymentSearchParams = {}): Observable<PageResponse<FeePayment>> {
    let httpParams = new HttpParams()
      .set('page', String(params.page ?? 0))
      .set('size', String(params.size ?? LIST_PAGE_SIZE));
    if (params.studentName?.trim()) {
      httpParams = httpParams.set('studentName', params.studentName.trim());
    }
    if (params.receiptNumber?.trim()) {
      httpParams = httpParams.set('receiptNumber', params.receiptNumber.trim());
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
    return this.http.get<PageResponse<FeePayment>>(this.apiUrl, { params: httpParams });
  }

  getAllPayments(): Observable<FeePayment[]> {
    return this.http.get<FeePayment[]>(this.apiUrl);
  }

  getPaymentsByStudentId(studentId: number): Observable<FeePayment[]> {
    return this.http.get<FeePayment[]>(`${this.apiUrl}/student/${studentId}`);
  }

  getPaymentById(id: number): Observable<FeePayment> {
    return this.http.get<FeePayment>(`${this.apiUrl}/${id}`);
  }

  updatePayment(id: number, payment: FeePayment): Observable<FeePayment> {
    return this.http.put<FeePayment>(`${this.apiUrl}/${id}`, payment);
  }

  deletePayment(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  getReceiptPdf(id: number): Observable<Blob> {
    return this.http.get(`${this.apiUrl}/${id}/receipt`, { responseType: 'blob' });
  }

  /** Download a single receipt PDF. */
  downloadReceipt(payment: Pick<FeePayment, 'id' | 'receiptNumber'>): Observable<void> {
    if (payment.id == null) {
      return of(undefined);
    }
    return this.getReceiptPdf(payment.id).pipe(
      tap((blob) => saveBlob(blob, receiptFilename(payment.receiptNumber, payment.id))),
      concatMap(() => of(undefined))
    );
  }

  /** Download one or more receipts with a short stagger (avoids browser popup blocking). */
  downloadReceipts(payments: Array<Pick<FeePayment, 'id' | 'receiptNumber'>>): Observable<void> {
    const items = payments.filter((p) => p.id != null);
    if (!items.length) {
      return of(undefined);
    }
    return from(items).pipe(
      concatMap((payment, index) =>
        of(payment).pipe(
          delay(index === 0 ? 0 : 350),
          concatMap((p) => this.downloadReceipt(p))
        )
      ),
      last(),
      map(() => undefined)
    );
  }
}
