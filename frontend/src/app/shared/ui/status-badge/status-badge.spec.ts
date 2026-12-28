import { TestBed } from '@angular/core/testing';
import { StatusBadge } from './status-badge';

describe('StatusBadge', () => {
  it('turns PENDING_CONFIRMATION into an orange "Pending confirmation" pill', async () => {
    const fixture = TestBed.createComponent(StatusBadge);
    fixture.componentRef.setInput('status', 'PENDING_CONFIRMATION');
    await fixture.whenStable();
    const badge = (fixture.nativeElement as HTMLElement).querySelector('.badge')!;
    expect(badge.textContent).toBe('Pending confirmation');
    expect(badge.classList).toContain('badge--warning');
  });
});
