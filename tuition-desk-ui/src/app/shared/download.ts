/** Trigger a browser file download from a Blob. */
export function saveBlob(blob: Blob, filename: string): void {
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  anchor.click();
  URL.revokeObjectURL(url);
}

export function receiptFilename(receiptNumber?: string | null, id?: number | null): string {
  const safe = (receiptNumber || String(id || 'payment')).replace(/[^\w.\-]+/g, '_');
  return `receipt-${safe}.pdf`;
}
