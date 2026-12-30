import { Injectable } from '@angular/core';
import { AbstractControl } from '@angular/forms';
import { ErrorStateMatcher } from '@angular/material/core';

/**
 * When a field is shown in red: its value is wrong, the user has changed it, and has left it.
 * So a field stays neutral when the user only clicks in it, and when a form is emptied after a save
 * (the default rule of Angular Material shows both in red).
 *
 * To show every error at once (button clicked too early), a page calls
 * form.markAllAsTouched() and form.markAllAsDirty().
 *
 * Pages with a form must not import MatChipsModule: it puts the default rule back.
 * Import MatChip, MatChipSet... instead.
 */
@Injectable()
export class TouchedErrorStateMatcher implements ErrorStateMatcher {
  isErrorState(control: AbstractControl | null): boolean {
    return !!control && control.invalid && control.touched && control.dirty;
  }
}
