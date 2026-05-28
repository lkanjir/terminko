import type { PageResponse } from "../types/pageResponse";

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
