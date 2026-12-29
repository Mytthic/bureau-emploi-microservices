import { ALL, TO_CHECK, matches, withCounts } from './filters';

describe('status filters', () => {
  it('"To check" keeps the new and the contested items', () => {
    const kept = ['PENDING', 'DISPUTED', 'PUBLISHED', 'REJECTED'].filter((s) =>
      matches(TO_CHECK, s),
    );
    expect(kept).toEqual(['PENDING', 'DISPUTED']);
  });

  it('counts the items of each chip', () => {
    const items = [{ status: 'ACTIVE' }, { status: 'ACTIVE' }, { status: 'CLOSED' }];
    const chips = withCounts(
      [
        [ALL, 'All'],
        ['ACTIVE', 'Active'],
      ],
      items,
    );
    expect(chips.map((chip) => chip.count)).toEqual([3, 2]);
  });
});
