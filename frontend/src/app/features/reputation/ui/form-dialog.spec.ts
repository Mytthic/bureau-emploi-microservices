import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { of, throwError } from 'rxjs';
import { FormDialog, FormDialogData, isReference } from './form-dialog';

describe('FormDialog', () => {
  const close = vi.fn();
  const submit = vi.fn();

  function open(fields: FormDialogData['fields']) {
    const data: FormDialogData = { title: 'Test', confirmText: 'Send', fields, submit };
    TestBed.configureTestingModule({
      providers: [
        { provide: MAT_DIALOG_DATA, useValue: data },
        { provide: MatDialogRef, useValue: { close, disableClose: false } },
      ],
    });
    const fixture = TestBed.createComponent(FormDialog);
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    return {
      page,
      type(text: string) {
        const area = page.querySelector('textarea')!;
        area.value = text;
        area.dispatchEvent(new Event('input'));
      },
      send() {
        page.querySelector('form')!.dispatchEvent(new Event('submit'));
        fixture.detectChanges();
      },
    };
  }

  const reason = { key: 'reason', label: 'Reason', type: 'textarea', required: true } as const;

  beforeEach(() => {
    close.mockReset();
    submit.mockReset();
  });

  it('does not send a required text made of spaces', () => {
    const dialog = open([reason]);
    dialog.type('   ');
    dialog.send();
    expect(submit).not.toHaveBeenCalled();
    expect(dialog.page.textContent).toContain('Reason is required');
  });

  it('sends the trimmed values without the empty ones, then closes', () => {
    submit.mockReturnValue(of({ id: '1' }));
    const dialog = open([reason, { key: 'extra', label: 'Extra', type: 'text' }]);
    dialog.type('  false review ');
    dialog.send();
    expect(submit).toHaveBeenCalledWith({ reason: 'false review' });
    expect(close).toHaveBeenCalledWith({ id: '1' });
  });

  it('stays open with the text when the backend refuses', () => {
    submit.mockReturnValue(throwError(() => new Error('409')));
    const dialog = open([reason]);
    dialog.type('my long text');
    dialog.send();
    expect(close).not.toHaveBeenCalled();
    expect(dialog.page.querySelector('textarea')!.value).toBe('my long text');
  });

  it('asks for at least one star', () => {
    const dialog = open([{ key: 'rating', label: 'Rating', type: 'rating' }]);
    dialog.send();
    expect(submit).not.toHaveBeenCalled();
    expect(dialog.page.textContent).toContain('Choose from 1 to 5 stars');
  });

  it('recognises a full reference', () => {
    expect(isReference(' 3f2b8c1e-1234-4abc-9def-0123456789ab ')).toBe(true);
    expect(isReference('3f2b8c1e')).toBe(false);
  });
});
