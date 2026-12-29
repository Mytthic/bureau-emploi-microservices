import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { of } from 'rxjs';
import { AuthService } from '@core/auth/auth.service';
import { FormDialog, FormDialogData } from './form-dialog';

const SEARCH = 'http://localhost:8080/api/candidates/search';
const AHMED = { userId: 'id-of-ahmed', fullName: 'Ahmed Ben Ali', city: 'Tunis' };
const ME = { userId: 'my-id', fullName: 'Ahmed Me', city: null };

/** The picker waits 300 ms after the last letter. */
const wait = () => new Promise((resolve) => setTimeout(resolve, 350));

describe('candidate picker', () => {
  const submit = vi.fn();

  function open() {
    submit.mockReset().mockReturnValue(of({}));
    const data: FormDialogData = {
      title: 'Test',
      confirmText: 'Send',
      fields: [{ key: 'candidateId', label: 'Candidate', type: 'candidate', required: true }],
      submit,
    };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: AuthService, useValue: { userId: () => ME.userId } },
        { provide: MAT_DIALOG_DATA, useValue: data },
        { provide: MatDialogRef, useValue: { close: vi.fn(), disableClose: false } },
      ],
    });
    const http = TestBed.inject(HttpTestingController);
    const fixture = TestBed.createComponent(FormDialog);
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    const input = page.querySelector('input')!;
    return {
      http,
      page,
      input,
      async type(text: string) {
        input.dispatchEvent(new Event('focusin'));
        input.value = text;
        input.dispatchEvent(new Event('input'));
        await wait();
        fixture.detectChanges();
      },
      wait,
      refresh: () => fixture.detectChanges(),
      options: () => [...document.querySelectorAll<HTMLElement>('mat-option')],
      send() {
        page.querySelector('form')!.dispatchEvent(new Event('submit'));
        fixture.detectChanges();
      },
    };
  }

  it('searches by name, shows the name and sends the id', async () => {
    const form = open();
    await form.type('ahm');
    form.http.expectOne(`${SEARCH}?name=ahm`).flush([AHMED, ME]);
    form.refresh();
    expect(form.options()).toHaveLength(1); // nobody can recommend themselves
    expect(form.options()[0].textContent).toContain('Ahmed Ben Ali');
    expect(form.options()[0].textContent).toContain('(Tunis)');

    form.options()[0].click();
    form.refresh();
    expect(form.input.value).toBe('Ahmed Ben Ali');
    // the list still shows the chosen person, and does not search their id
    await form.wait();
    form.http.expectNone(() => true);
    form.input.dispatchEvent(new Event('focusin'));
    form.refresh();
    expect(form.options()[0].textContent).toContain('Ahmed Ben Ali');

    form.send();
    expect(submit).toHaveBeenCalledWith({ candidateId: 'id-of-ahmed' });
  });

  it('does not search with one letter, and refuses a name that was not chosen', async () => {
    const form = open();
    await form.type('a');
    form.http.expectNone(() => true);
    expect(form.options()[0].textContent).toContain('Type at least 2 letters');
    form.send();
    expect(submit).not.toHaveBeenCalled();
    expect(form.page.textContent).toContain('Choose a candidate in the list');
  });
});
