import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { MAT_DIALOG_DATA, MatDialogRef } from '@angular/material/dialog';
import { of } from 'rxjs';
import { CompanyName } from './company-name';
import { FormDialog, FormDialogData } from './form-dialog';

describe('companies by name', () => {
  const id = '3f2b8c1e-1234-4abc-9def-0123456789ab';
  const submit = vi.fn();
  let http: HttpTestingController;

  function answer(companies: object[]) {
    http.expectOne('http://localhost:8080/api/recruiters/companies').flush(companies);
  }
  const techSolutions = {
    recruiterId: id,
    companyName: 'TechSolutions',
    companySector: 'IT',
  };

  function openForm(value: string) {
    const fixture = TestBed.createComponent(FormDialog);
    fixture.detectChanges();
    const page = fixture.nativeElement as HTMLElement;
    return { fixture, page, input: page.querySelector('input')!, value };
  }

  beforeEach(() => {
    submit.mockReset().mockReturnValue(of({}));
  });

  function setup(value = '') {
    const data: FormDialogData = {
      title: 'Test',
      confirmText: 'Send',
      fields: [{ key: 'recruiterId', label: 'Company', type: 'company', required: true, value }],
      submit,
    };
    TestBed.configureTestingModule({
      providers: [
        provideHttpClient(),
        provideHttpClientTesting(),
        { provide: MAT_DIALOG_DATA, useValue: data },
        { provide: MatDialogRef, useValue: { close: vi.fn(), disableClose: false } },
      ],
    });
    http = TestBed.inject(HttpTestingController);
  }

  it('shows the name, and never the id when the name is unknown', () => {
    setup();
    const fixture = TestBed.createComponent(CompanyName);
    fixture.componentRef.setInput('id', id);
    fixture.detectChanges();
    answer([techSolutions]);
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toBe('TechSolutions');

    fixture.componentRef.setInput('id', 'aaaaaaaa-1234-4abc-9def-0123456789ab');
    fixture.detectChanges();
    expect(fixture.nativeElement.textContent).toBe('Name not available');
  });

  it('refuses letters that are not a company of the list', () => {
    setup();
    const { fixture, page, input } = openForm('');
    answer([techSolutions]);
    input.value = 'Tech';
    input.dispatchEvent(new Event('input'));
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    fixture.detectChanges();
    expect(submit).not.toHaveBeenCalled();
    expect(page.textContent).toContain('Choose a company in the list');
  });

  it('shows the name of a company chosen before, and sends its id', async () => {
    setup(id);
    const { fixture, page, input } = openForm(id);
    await fixture.whenStable();
    expect(input.value).toBe(''); // names not loaded yet: no id on screen
    answer([techSolutions]);
    fixture.detectChanges();
    await fixture.whenStable();
    expect(input.value).toBe('TechSolutions');
    page.querySelector('form')!.dispatchEvent(new Event('submit'));
    expect(submit).toHaveBeenCalledWith({ recruiterId: id });
  });
});
