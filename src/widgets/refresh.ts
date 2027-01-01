import { WIDGETS_SUPPORTED } from '@/widgets/platform';

/**
 * Repaints every widget on the home screen from what is currently in storage.
 *
 * A placed widget keeps its own time: the seconds tick live when the format
 * includes the clock, and Android may update the day count up to about ten
 * minutes late. What it cannot know is that a timer changed, so the app pushes
 * a fresh snapshot after a save.
 *
 * Cheap when no widgets are placed: the implementation asks Android for the
 * placed instances first and draws nothing when there are none.
 */
export async function refreshTimerWidgets(): Promise<void> {
  if (!WIDGETS_SUPPORTED) {
    return;
  }
  // Required, not imported: see `platform.ts`.
  // eslint-disable-next-line @typescript-eslint/no-require-imports
  const { refreshAndroidWidgets } = require('@/widgets/refresh-android') as {
    refreshAndroidWidgets: () => Promise<void>;
  };
  return refreshAndroidWidgets();
}
