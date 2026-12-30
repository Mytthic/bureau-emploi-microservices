import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { of, throwError } from 'rxjs';
import { ApplicationFormDialog } from './application-form-dialog';

const CVS = 'http://localhost:8080/api/candidates/me/cvs';

describe('apply to a job offer', () => {
  function open(submit: ReturnType<typeof vi.fn>) {
    const close = vi.fn();
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: MAT_DIALOG_DATA, useValue: { job: { id: 'j1', title: 'Java developer' }, submit } },
        { provide: MatDialogRef, useValue: { close, disableClose: false } },
      ],
    });
    const fixture = TestBed.createComponent(ApplicationFormDialog);
    const send = () => {
      fixture.detectChanges();
      (fixture.nativeElement as HTMLElement).querySelector<HTMLButtonElement>('button[type=submit]')!.click();
    };
    return { close, send, fixture, cvs: TestBed.inject(HttpTestingController).expectOne(CVS) };
  }

  it('proposes the main PDF of the dossier, and closes once it is sent', () => {
    const submit = vi.fn(() => of({ id: 'a1' }));
    const { close, send, cvs } = open(submit);
    cvs.flush([
      { id: 'word', fileName: 'old.docx', isPrimary: false },
      { id: 'other', fileName: 'other.pdf', isPrimary: false },
      { id: 'main', fileName: 'main.pdf', isPrimary: true },
    ]);
    send();
    expect(submit).toHaveBeenCalledWith('main', null);
    expect(close).toHaveBeenCalled();
  });

  it('stays open after an error: the cover letter is not lost', () => {
    const { close, send, cvs, fixture } = open(vi.fn(() => throwError(() => new Error('503'))));
    cvs.flush([{ id: 'main', fileName: 'main.pdf', isPrimary: true }]);
    fixture.detectChanges();
    const letter = (fixture.nativeElement as HTMLElement).querySelector('textarea')!;
    letter.value = 'My letter';
    letter.dispatchEvent(new Event('input'));
    send();
    expect(close).not.toHaveBeenCalled();
    expect(letter.value).toBe('My letter');
  });

  it('without a dossier, a PDF must be chosen', () => {
    const submit = vi.fn();
    const { send, cvs } = open(submit);
    cvs.flush(null, { status: 404, statusText: 'Not Found' });
    send();
    expect(submit).not.toHaveBeenCalled();
  });
});
