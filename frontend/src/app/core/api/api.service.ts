import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { environment } from '@env';

/** Query parameters, e.g. { status: 'PENDING', page: 0 }. Empty values are skipped. */
export type QueryParams = Record<string, string | number | boolean | null | undefined>;

/**
 * The ONE way to call the backend.
 *
 * - You only give the path: `api.get<Job[]>('/api/jobs')`. The gateway URL is added for you.
 * - The Keycloak token is added automatically by the interceptor (see keycloak.config.ts).
 * - Errors (401, 403, 503, ...) are shown automatically by http-error.interceptor.ts.
 *
 * Example in a feature service:
 *   @Injectable({ providedIn: 'root' })
 *   export class JobsApi {
 *     private api = inject(ApiService);
 *     list() { return this.api.get<Job[]>('/api/jobs'); }
 *     create(body: JobRequest) { return this.api.post<Job>('/api/jobs', body); }
 *   }
 */
@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  get<T>(path: string, params?: QueryParams): Observable<T> {
    return this.http.get<T>(this.url(path), { params: this.toParams(params) });
  }

  post<T>(path: string, body?: unknown, params?: QueryParams): Observable<T> {
    return this.http.post<T>(this.url(path), body ?? {}, { params: this.toParams(params) });
  }

  put<T>(path: string, body?: unknown): Observable<T> {
    return this.http.put<T>(this.url(path), body ?? {});
  }

  patch<T>(path: string, body?: unknown, params?: QueryParams): Observable<T> {
    return this.http.patch<T>(this.url(path), body ?? {}, { params: this.toParams(params) });
  }

  delete<T = void>(path: string): Observable<T> {
    return this.http.delete<T>(this.url(path));
  }

  private url(path: string): string {
    return environment.apiUrl + (path.startsWith('/') ? path : '/' + path);
  }

  private toParams(params?: QueryParams): HttpParams | undefined {
    if (!params) return undefined;
    let result = new HttpParams();
    for (const [key, value] of Object.entries(params)) {
      if (value !== null && value !== undefined && value !== '') {
        result = result.set(key, String(value));
      }
    }
    return result;
  }
}

/**
 * Some endpoints return a plain list `[...]`, others a Spring `Page` `{ content: [...] }`.
 * `asList(response)` always gives you the array.
 */
export type ListOrPage<T> = T[] | { content: T[] };

export function asList<T>(response: ListOrPage<T> | null | undefined): T[] {
  if (!response) return [];
  return Array.isArray(response) ? response : (response.content ?? []);
}
