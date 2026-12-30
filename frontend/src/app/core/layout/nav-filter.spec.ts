import { canSee, filterNavigation } from './nav-filter';
import { NavSection } from './nav.model';
import { Role } from '@core/auth/roles';

describe('menu filtering', () => {
  const sections: NavSection[] = [
    { title: 'Public', items: [{ label: 'Jobs', icon: 'work', route: '/jobs', public: true }] },
    { title: 'Logged in', items: [{ label: 'Profile', icon: 'badge', route: '/candidates' }] },
    {
      title: 'Recruiters',
      items: [{ label: 'My offers', icon: 'work', route: '/jobs/mine', roles: [Role.RECRUTEUR] }],
    },
  ];

  it('shows only public links to a visitor', () => {
    expect(filterNavigation(sections, false, []).map((s) => s.title)).toEqual(['Public']);
  });

  it('hides role links from users without the role', () => {
    const titles = filterNavigation(sections, true, [Role.CANDIDAT]).map((s) => s.title);
    expect(titles).toEqual(['Public', 'Logged in']);
  });

  it('shows a public link with roles to the visitors and to these roles only', () => {
    const item = { ...sections[0].items[0], roles: [Role.RECRUTEUR] };
    expect(canSee(item, false, [])).toBe(true);
    expect(canSee(item, true, [Role.RECRUTEUR])).toBe(true);
    expect(canSee(item, true, [Role.CANDIDAT])).toBe(false);
  });

  it('shows role links to users with the role', () => {
    expect(canSee(sections[2].items[0], true, [Role.RECRUTEUR])).toBe(true);
  });
});
