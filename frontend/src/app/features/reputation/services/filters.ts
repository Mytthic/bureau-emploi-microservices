import { FilterOption } from '../ui';

/** The first chip of the moderation pages: new items + contested items. */
export const TO_CHECK = 'TO_CHECK';
export const ALL = 'ALL';

/** Does an item with this status stay in the list when this chip is selected? */
export function matches(filter: string, status: string): boolean {
  if (filter === ALL) return true;
  if (filter === TO_CHECK) return status === 'PENDING' || status === 'DISPUTED';
  return filter === status;
}

/** Builds the chips [["ACTIVE", "Active"], ...] with the number of items of each one. */
export function withCounts(
  chips: [value: string, label: string][],
  items: { status: string }[],
): FilterOption[] {
  return chips.map(([value, label]) => ({
    value,
    label,
    count: items.filter((item) => matches(value, item.status)).length,
  }));
}
