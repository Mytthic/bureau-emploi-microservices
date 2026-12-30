import { Component, OnInit, inject, signal } from '@angular/core';
import { FormBuilder, ReactiveFormsModule, Validators } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { MatButtonModule } from '@angular/material/button';
import { MatIconModule } from '@angular/material/icon';
import { AuthService } from '@core/auth/auth.service';
import { Role } from '@core/auth/roles';
import { environment } from '@env';
import { UsersApi } from '../../users.api';

/** Sign up: the visitor says who they are (candidate, recruiter or trainer) and fills the form. */
@Component({
  selector: 'app-register',
  imports: [ReactiveFormsModule, RouterLink, MatButtonModule, MatIconModule],
  templateUrl: './register.html',
  styleUrl: './register.scss',
})
export class Register implements OnInit {
  private readonly api = inject(UsersApi);
  private readonly fb = inject(FormBuilder);
  private readonly router = inject(Router);
  protected readonly auth = inject(AuthService);

  protected readonly appName = environment.appName;
  protected readonly advantages = [
    { icon: 'work', text: 'Find a job and follow your applications' },
    { icon: 'groups', text: 'Recruit the right candidates' },
    { icon: 'school', text: 'Follow trainings and earn certificates' },
    { icon: 'verified_user', text: 'Trust companies with real reviews' },
  ];

  /** The agents and the admins are created by an admin, on the page "Users". */
  protected readonly choices = [
    {
      role: Role.CANDIDAT,
      icon: 'person_search',
      label: 'Candidate',
      text: 'I am looking for a job',
    },
    {
      role: Role.RECRUTEUR,
      icon: 'business_center',
      label: 'Recruiter',
      text: 'I hire for my company',
    },
    { role: Role.FORMATEUR, icon: 'school', label: 'Trainer', text: 'I give trainings' },
  ];
  protected readonly fields = [
    {
      name: 'firstName',
      label: 'First name',
      type: 'text',
      autocomplete: 'given-name',
      hint: '',
      error: 'The first name is required',
    },
    {
      name: 'lastName',
      label: 'Last name',
      type: 'text',
      autocomplete: 'family-name',
      hint: '',
      error: 'The last name is required',
    },
    {
      name: 'email',
      label: 'Email',
      type: 'email',
      autocomplete: 'email',
      hint: '',
      error: 'Write a valid email, for example name@example.com',
    },
    {
      name: 'username',
      label: 'Username',
      type: 'text',
      autocomplete: 'username',
      hint: 'You use it to log in',
      error: '3 to 30 letters or digits, no accents',
    },
    {
      name: 'password',
      label: 'Password',
      type: 'password',
      autocomplete: 'new-password',
      hint: '8 characters or more, a letter and a digit',
      error: '8 characters or more, a letter and a digit',
    },
  ] as const;
  protected readonly saving = signal(false);
  protected readonly showPassword = signal(false);

  // The same rules as in user-service (src/validation.js)
  protected readonly form = this.fb.nonNullable.group({
    role: [Role.CANDIDAT as Role],
    firstName: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    lastName: ['', [Validators.required, Validators.pattern(/\S/), Validators.maxLength(100)]],
    email: ['', [Validators.required, Validators.pattern(/^\s*[^\s@]+@[^\s@]+\.[^\s@]+\s*$/)]],
    username: ['', [Validators.required, Validators.pattern(/^\s*[a-zA-Z0-9._-]{3,30}\s*$/)]],
    password: ['', [Validators.required, Validators.pattern(/^(?=.*\p{L})(?=.*\d).{8,100}$/u)]],
  });

  ngOnInit(): void {
    if (this.auth.isLoggedIn()) this.router.navigateByUrl('/account/profile');
  }

  protected hasError(name: (typeof this.fields)[number]['name']): boolean {
    const control = this.form.controls[name];
    return control.invalid && control.touched;
  }

  protected send(): void {
    this.form.markAllAsTouched();
    if (this.form.invalid || this.saving()) return;

    this.saving.set(true);
    this.api.register(this.form.getRawValue()).subscribe({
      // The account exists: log in once, then fill the profile
      next: (account) => this.auth.login('/account/profile', account.username),
      error: () => this.saving.set(false), // the message is shown by the HTTP error interceptor
    });
  }
}
