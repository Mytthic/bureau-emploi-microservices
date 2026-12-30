import { DatePipe } from '@angular/common';
import { HttpClient, HttpContext } from '@angular/common/http';
import { Component, computed, inject, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { RouterLink } from '@angular/router';
import { MatBadgeModule } from '@angular/material/badge';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { MatMenuModule } from '@angular/material/menu';
import { EMPTY, catchError, exhaustMap, filter, timer } from 'rxjs';
import { SKIP_ERROR_TOAST } from '@core/api/http-error.interceptor';
import { environment } from '@env';

export interface AppNotification {
  id: string;
  icon: string;
  title: string;
  text: string;
  /** The page to open, e.g. /applications/<id> */
  link: string;
  read: boolean;
  createdAt: string;
}

const URL = `${environment.apiUrl}/api/notifications`;
const EVERY_15_SECONDS = 15_000;

/**
 * The bell of the header: the number of new notifications, and the list when it is open.
 * The other services send events to RabbitMQ, user-service saves them as notifications,
 * and this component asks for them every 15 seconds.
 */
@Component({
  selector: 'app-notification-bell',
  imports: [DatePipe, RouterLink, MatBadgeModule, MatButtonModule, MatIconModule, MatMenuModule],
  templateUrl: './notification-bell.html',
  styleUrl: './notification-bell.scss',
})
export class NotificationBell {
  private readonly http = inject(HttpClient);
  /** No error message at the bottom of the page: the next try comes 15 seconds later. */
  private readonly quiet = { context: new HttpContext().set(SKIP_ERROR_TOAST, true) };

  protected readonly items = signal<AppNotification[]>([]);
  protected readonly unread = signal(0);
  protected readonly label = computed(() =>
    this.unread() > 0 ? `Notifications, ${this.unread()} new` : 'Notifications',
  );
  private open = false;

  constructor() {
    timer(0, EVERY_15_SECONDS)
      .pipe(
        // The list does not move while the user reads it, and a hidden tab asks nothing
        filter(() => !this.open && !document.hidden),
        exhaustMap(() =>
          this.http
            .get<{ unread: number; items: AppNotification[] }>(URL, this.quiet)
            .pipe(catchError(() => EMPTY)),
        ),
        takeUntilDestroyed(),
      )
      .subscribe(({ unread, items }) => {
        if (this.open) return;
        this.unread.set(unread);
        this.items.set(items);
      });
  }

  /** The new ones stay blue until the list is closed. */
  opened(): void {
    this.open = true;
    if (this.unread() === 0) return;
    this.http.post(`${URL}/read`, {}, this.quiet).subscribe({
      next: () => this.unread.set(0),
      error: () => {},
    });
  }

  /** Only up to the newest one of the list: one that arrives at this moment is kept. */
  clear(): void {
    const until = this.items()[0].createdAt;
    this.http.delete(URL, { params: { until } }).subscribe({
      next: () => {
        this.items.set([]);
        this.unread.set(0);
      },
      error: () => {}, // the message at the bottom of the page says it
    });
  }

  closed(): void {
    this.open = false;
    if (this.unread() === 0) this.items.update((all) => all.map((n) => ({ ...n, read: true })));
  }
}
