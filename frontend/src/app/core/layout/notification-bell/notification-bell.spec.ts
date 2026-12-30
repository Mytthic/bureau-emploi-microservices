import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { provideRouter } from '@angular/router';
import { environment } from '@env';
import { NotificationBell } from './notification-bell';

const URL = `${environment.apiUrl}/api/notifications`;

describe('NotificationBell', () => {
  it('shows the number of new notifications, and marks them as read when it is opened', async () => {
    TestBed.configureTestingModule({
      providers: [provideHttpClient(), provideHttpClientTesting(), provideRouter([])],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(NotificationBell);
    await new Promise((resolve) => setTimeout(resolve, 5)); // the first question to the server
    http.expectOne(URL).flush({
      unread: 1,
      items: [
        {
          id: '1',
          icon: 'event',
          title: 'You have an interview',
          text: 'Java Developer, TechCorp',
          link: '/applications/1',
          read: false,
          createdAt: '2026-12-30T10:00:00Z',
        },
      ],
    });
    fixture.detectChanges();
    const button: HTMLButtonElement = fixture.nativeElement.querySelector('button');
    expect(button.getAttribute('aria-label')).toBe('Notifications, 1 new');

    button.click();
    fixture.detectChanges();
    expect(document.body.textContent).toContain('Java Developer, TechCorp');
    http.expectOne(`${URL}/read`).flush(null);
    fixture.detectChanges();
    expect(button.getAttribute('aria-label')).toBe('Notifications');

    const clear = [...document.querySelectorAll('button')].find(
      (b) => b.textContent === 'Clear all',
    );
    clear!.click();
    http.expectOne(`${URL}?until=2026-12-30T10:00:00Z`).flush(null);
    fixture.detectChanges();
    expect(document.body.textContent).toContain('Nothing new for you.');
    fixture.destroy();
  });
});
