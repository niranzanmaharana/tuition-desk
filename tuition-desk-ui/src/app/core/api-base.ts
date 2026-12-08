/** Backend origin used for API calls and static uploads (logos). */
export const API_ORIGIN = 'http://localhost:8080';

/** Turn a public path like `/uploads/logos/tenant-1.png` into an absolute URL. */
export function resolveAssetUrl(path: string | null | undefined): string | null {
  if (!path) {
    return null;
  }
  if (path.startsWith('http://') || path.startsWith('https://') || path.startsWith('blob:')) {
    return path;
  }
  return `${API_ORIGIN}${path.startsWith('/') ? path : `/${path}`}`;
}
