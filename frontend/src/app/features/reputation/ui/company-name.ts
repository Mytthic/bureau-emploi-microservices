import { Component, computed, inject, input } from '@angular/core';
import { Companies } from '../services/companies';

/** The name of a company from its id: <app-company-name [id]="review.recruiterId" /> */
@Component({
  selector: 'app-company-name',
  template: `{{ text() }}`,
})
export class CompanyName {
  private readonly companies = inject(Companies);
  readonly id = input.required<string>();

  protected readonly text = computed(
    () =>
      this.companies.nameOf(this.id()) ??
      (this.companies.loading() ? 'Loading...' : 'Name not available'),
  );

  constructor() {
    this.companies.load();
  }
}
