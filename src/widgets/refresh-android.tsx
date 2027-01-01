import { getWidgetInfo } from 'react-native-android-widget';

import { loadTimers, loadWidgetBindings } from '@/store/storage';
import { paintWidget } from '@/widgets/native-widget-android';
import { snapshotForWidget } from '@/widgets/widget-snapshot';
import { WIDGET_NAMES, variantOf } from '@/widgets/widget-variants';

/**
 * The Android half of `refreshTimerWidgets`. Only ever reached through that
 * guard, so it may import the widget library directly.
 */
export async function refreshAndroidWidgets(): Promise<void> {
  const [bindings, timers] = await Promise.all([loadWidgetBindings(), loadTimers()]);

  await Promise.all(
    WIDGET_NAMES.map(async (widgetName) => {
      // A widget that will not redraw is no reason to fail the save that
      // triggered this, so it is logged the way the storage layer logs.
      const warn = (error: unknown) => {
        console.warn('[time-since] failed to refresh widget', widgetName, error);
      };

      try {
        const variant = variantOf(widgetName);
        const placed = await getWidgetInfo(widgetName);
        // Caught one by one, so one failure does not stop the others.
        await Promise.all(
          placed.map(({ widgetId }) =>
            paintWidget(widgetId, snapshotForWidget(widgetId, variant, bindings, timers)).catch(
              warn
            )
          )
        );
      } catch (error) {
        warn(error);
      }
    })
  );
}
