import type { PageResponse } from "../types/pageResponse";

// Reference lists are used by selectors as well as tables, so fetch every page.
export async function allPages<T>(fetchPage: (page: number, size: number) => Promise<PageResponse<T> | T[]>): Promise<T[]> {
  const items: T[] = [];
  for (let page = 0; ; page++) {
    const data = await fetchPage(page, 100);
    items.push(...listFromPageOrArray(data));
    if (Array.isArray(data) || data.last || page + 1 >= data.totalPages) return items;
    if (data.content.length === 0 || data.page !== page) {
      throw new Error("The API returned an inconsistent page response.");
    }
  }
}

export function listFromPageOrArray<T>(data: PageResponse<T> | T[]): T[] {
  if (Array.isArray(data)) {
    return data;
  }

  if (isPageResponse(data)) {
    return data.content;
  }

  throw new Error("Expected an API list response, but received a different payload.");
}

export function numberFromResponse(data: unknown): number {
  if (typeof data === "number" && Number.isFinite(data)) {
    return data;
  }

  throw new Error("Expected an API numeric response, but received a different payload.");
}

function isPageResponse<T>(data: PageResponse<T> | T[] | unknown): data is PageResponse<T> {
  return typeof data === "object" && data !== null && "content" in data && Array.isArray((data as PageResponse<T>).content);
}
