import type { Timer } from '@/types/timer';
import { signedElapsedMs } from '@/utils/elapsed';
import { formatDuration } from '@/utils/format-duration';

/**
 * The duration string for a widget's timer, as listed on the configuration
 * screen.
 *
 * Deliberately the app's own `formatDuration` against the timer's own `format`,
 * so the list and the row a timer came from never disagree about what it reads.
 *
 * The home screen widget itself is not drawn from this string. It is painted
 * natively from timestamps (see `widget-snapshot.ts`): if the format includes
 * `time` the seconds tick live, and Android may update the day count up to about
 * ten minutes late.
 */
export function formatForWidget(timer: Timer, now: number): string {
  return formatDuration(signedElapsedMs(timer, now), timer.format);
}
