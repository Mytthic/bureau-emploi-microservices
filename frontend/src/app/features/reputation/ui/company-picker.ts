import {
  Component,
  DestroyRef,
  OnInit,
  computed,
  inject,
  input,
  output,
  signal,
} from '@angular/core';
import { takeUntilDestroyed, toObservable } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import { Companies } from '../services/companies';

/**
 * Choose a company by its name: type some letters, then pick it in the list.
 * The user only sees names; the value of the control is the id of the chosen company.
 *   <app-company-picker [control]="company" (picked)="open($event)" />
 */
@Component({
  selector: 'app-company-picker',
  imports: [ReactiveFormsModule, MatAutocompleteModule, MatFormFieldModule, MatInputModule],
  template: `
    <mat-form-field subscriptSizing="dynamic">
      <mat-label>Company</mat-label>
      <input
        matInput
        placeholder="Type a name"
        autocomplete="off"
        [formControl]="control()"
        [matAutocomplete]="auto"
        [required]="required()"
      />
      <mat-autocomplete
        #auto="matAutocomplete"
        autoActiveFirstOption
        [displayWith]="nameOf"
        (optionSelected)="picked.emit($event.option.value)"
      >
        @for (company of found(); track company.recruiterId) {
          <mat-option [value]="company.recruiterId">
            {{ company.companyName }} ({{ company.companySector }})
          </mat-option>
        } @empty {
          <mat-option disabled>
            {{ companies.loading() ? 'Loading...' : 'No verified company with this name' }}
          </mat-option>
        }
      </mat-autocomplete>
      <mat-error>Choose a company in the list</mat-error>
    </mat-form-field>
  `,
  styles: `
    :host,
    mat-form-field {
      display: block;
      width: 100%;
    }
  `,
})
export class CompanyPicker implements OnInit {
  protected readonly companies = inject(Companies);
  private readonly destroyRef = inject(DestroyRef);

  readonly control = input.required<FormControl<string>>();
  readonly required = input(false);
  readonly picked = output<string>();

  /** What is in the field: the letters typed, or the id of the chosen company. */
  private readonly text = signal('');
  protected readonly found = computed(() => {
    const text = this.text().trim().toLowerCase();
    const list = this.companies.list();
    return this.companies.nameOf(this.text())
      ? list // a company is already chosen: show all of them, to change it easily
      : list.filter((company) => company.companyName.toLowerCase().includes(text));
  });
  private readonly list$ = toObservable(this.companies.list);

  /** Never shows an id: while the names are loading, the field stays empty. */
  protected readonly nameOf = (value: string | null) =>
    this.companies.nameOf(value ?? '') ?? (isId(value) ? '' : (value ?? ''));

  ngOnInit(): void {
    const control = this.control();
    this.companies.load();
    this.text.set(control.value);
    control.valueChanges
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe((value) => this.text.set(value ?? ''));
    // The names can arrive after the value: write it again to show the name.
    this.list$
      .pipe(takeUntilDestroyed(this.destroyRef))
      .subscribe(() => control.setValue(control.value));
  }
}

const isId = (value: string | null) =>
  /^[0-9a-f]{8}-([0-9a-f]{4}-){3}[0-9a-f]{12}$/i.test(value ?? '');
