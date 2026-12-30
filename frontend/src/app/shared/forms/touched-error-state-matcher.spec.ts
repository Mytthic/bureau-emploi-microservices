import { FormControl, FormGroup, Validators } from '@angular/forms';
import { TouchedErrorStateMatcher } from './touched-error-state-matcher';

describe('TouchedErrorStateMatcher', () => {
  const matcher = new TouchedErrorStateMatcher();
  const newForm = () =>
    new FormGroup({
      title: new FormControl('', { nonNullable: true, validators: Validators.required }),
    });

  it('stays neutral when the user only clicks in an empty field and leaves', () => {
    const { title } = newForm().controls;
    title.markAsTouched();
    expect(matcher.isErrorState(title)).toBe(false);
  });

  it('is red when the user empties a required field', () => {
    const { title } = newForm().controls;
    title.markAsDirty();
    title.markAsTouched();
    expect(matcher.isErrorState(title)).toBe(true);
  });

  it('stays neutral when the form is emptied after a save, even if the field loses the focus after', () => {
    const form = newForm();
    form.controls.title.setValue('Master');
    form.controls.title.markAsDirty();
    form.controls.title.markAsTouched();
    form.reset();
    form.controls.title.markAsTouched(); // the field that had the focus is left
    expect(matcher.isErrorState(form.controls.title)).toBe(false);
  });

  it('is red when the page asks to show every error', () => {
    const form = newForm();
    form.markAllAsTouched();
    form.markAllAsDirty();
    expect(matcher.isErrorState(form.controls.title)).toBe(true);
  });
});
