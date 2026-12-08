export interface PageResponse<T> {
  content: T[];
  page: number;
  size: number;
  totalElements: number;
  totalPages: number;
  hasNext: boolean;
}

/** Default page size for list/infinite-scroll loads. */
export const LIST_PAGE_SIZE = 20;

/** Allowed page sizes for "records per load" selectors. */
export const LIST_PAGE_SIZE_OPTIONS = [5, 10, 20, 50, 100] as const;

export type ListPageSize = (typeof LIST_PAGE_SIZE_OPTIONS)[number];
