import { Role } from '@core/auth/roles';

/** An account, as answered by user-service (MS0). */
export interface UserAccount {
  id: string;
  username: string;
  firstName: string;
  lastName: string;
  email: string;
  role: Role | null;
  enabled: boolean;
  createdAt: string | null;
  lastChange: { action: string; by: string; at: string } | null;
}

/** Body of PUT /api/users/me. */
export type AccountUpdate = Pick<UserAccount, 'firstName' | 'lastName' | 'email'>;

/** Body of POST /api/users/register and POST /api/admin/users. */
export interface NewAccount extends AccountUpdate {
  username: string;
  password: string;
  role: Role;
}
