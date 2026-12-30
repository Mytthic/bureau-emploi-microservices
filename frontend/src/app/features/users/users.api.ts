import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import { ApiService } from '@core/api/api.service';
import { Role } from '@core/auth/roles';
import { AccountUpdate, NewAccount, UserAccount } from './user.model';

/** MS0 user-service: sign up, my account, and the users for the admin. */
@Injectable({ providedIn: 'root' })
export class UsersApi {
  private readonly api = inject(ApiService);

  /** Public: a visitor signs up. */
  register(body: NewAccount): Observable<UserAccount> {
    return this.api.post('/api/users/register', body);
  }

  myAccount(): Observable<UserAccount> {
    return this.api.get('/api/users/me');
  }

  updateMyAccount(body: AccountUpdate): Observable<UserAccount> {
    return this.api.put('/api/users/me', body);
  }

  /** I cannot log in any more, until an admin activates my account again. */
  deactivateMyAccount(): Observable<void> {
    return this.api.post('/api/users/me/deactivate');
  }

  // ---------------------------------------------------------------- ADMIN

  list(filters: { role?: string; search?: string }): Observable<UserAccount[]> {
    return this.api.get('/api/admin/users', filters);
  }

  create(body: NewAccount): Observable<UserAccount> {
    return this.api.post('/api/admin/users', body);
  }

  setEnabled(id: string, enabled: boolean): Observable<UserAccount> {
    return this.api.patch(`/api/admin/users/${id}/enabled`, { enabled });
  }

  /** Only for a blocked account. It cannot be undone. */
  delete(id: string): Observable<void> {
    return this.api.delete(`/api/admin/users/${id}`);
  }

  setRole(id: string, role: Role): Observable<UserAccount> {
    return this.api.put(`/api/admin/users/${id}/role`, { role });
  }
}
