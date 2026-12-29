import { Component, DestroyRef, OnInit, inject, input, output, signal } from '@angular/core';
import { takeUntilDestroyed } from '@angular/core/rxjs-interop';
import { FormControl, ReactiveFormsModule } from '@angular/forms';
import { MatAutocompleteModule } from '@angular/material/autocomplete';
import { MatFormFieldModule } from '@angular/material/form-field';
import { MatInputModule } from '@angular/material/input';
import {
  EMPTY,
  Observable,
  catchError,
  debounceTime,
  map,
  of,
  startWith,
  switchMap,
  tap,
} from 'rxjs';
import { Candidate, Candidates } from '../services/candidates';
import { MyIdentity } from '../services/my-identity';

const MIN_LETTERS = 2;
const TOO_SHORT = `Type at least ${MIN_LETTERS} letters`;

/**
 * Choose a candidate by their name: type some letters, then pick the person in the list.
 * The user only sees names; the value of the control is the id of the chosen candidate.
 *   <app-candidate-picker [control]="candidate" (picked)="open($event)" />
 */
@Component({
  selector: 'app-candidate-picker',
  imports: [ReactiveFormsModule, MatAutocompleteModule, MatFormFieldModule, MatInputModule],
  template: `
    <mat-form-field subscriptSizing="dynamic">
      <mat-label>Candidate</mat-label>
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
        @for (candidate of found(); track candidate.userId) {
          <mat-option [value]="candidate.userId">
            {{ candidate.fullName }}
            @if (candidate.city) {
              ({{ candidate.city }})
            }
          </mat-option>
        } @empty {
          <mat-option disabled>{{ message() }}</mat-option>
        }
      </mat-autocomplete>
      <mat-error>Choose a candidate in the list</mat-error>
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
export class CandidatePicker implements OnInit {
  private readonly candidates = inject(Candidates);
  private readonly identity = inject(MyIdentity);
  private readonly destroyRef = inject(DestroyRef);

  readonly control = input.required<FormControl<string>>();
  readonly required = input(false);
  readonly picked = output<string>();

  protected readonly found = signal<Candidate[]>([]);
  protected readonly message = signal(TOO_SHORT);

  /** The value is an id only after a choice in the list, so its name is always known. */
  protected readonly nameOf = (value: string | null) =>
    this.candidates.nameOf(value ?? '') ?? value ?? '';

  ngOnInit(): void {
    this.control()
      .valueChanges.pipe(
        startWith(this.control().value),
        map((value) => (value ?? '').trim()),
        tap((text) => this.beforeSearch(text)),
        debounceTime(300),
        switchMap((text) => this.search(text)),
        takeUntilDestroyed(this.destroyRef),
      )
      .subscribe((found) => {
        this.found.set(found);
        this.message.set('No candidate with this name');
      });
  }

  /** Right after each letter, before the answer of MS1. */
  private beforeSearch(text: string): void {
    const chosen = this.candidates.of(text);
    this.found.set(chosen ? [chosen] : []);
    this.message.set(text.length < MIN_LETTERS ? TOO_SHORT : 'Searching...');
  }

  /** Nobody can recommend themselves: the connected user is not in the list. */
  private search(text: string): Observable<Candidate[]> {
    // Nothing to search: too short, or a candidate is already chosen (text = their id).
    if (text.length < MIN_LETTERS || this.candidates.of(text)) return EMPTY;
    return this.candidates.search(text).pipe(
      map((found) => found.filter((c) => c.userId !== this.identity.candidateId())),
      catchError(() => of([])), // the message is shown by the HTTP error interceptor
    );
  }
}
