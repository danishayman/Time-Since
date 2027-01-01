import type { WidgetTaskHandlerProps } from 'react-native-android-widget';

import { loadTimers, loadWidgetBindings, saveTimers, unbindWidget } from '@/store/storage';
import { applyRestart } from '@/utils/restarts';
import { forgetWidget, paintWidget } from '@/widgets/native-widget-android';
import { refreshAndroidWidgets } from '@/widgets/refresh-android';
import { snapshotForWidget } from '@/widgets/widget-snapshot';
import { RESTART_CLICK_ACTION, variantOf } from '@/widgets/widget-variants';

/**
 * Handles every home screen widget event for the app.
 *
 * This runs in a headless JavaScript task inside the app's own process, not in a
 * separate native extension, which is the reason the widgets need no copy of the
 * data: `loadTimers` reads the very same `AsyncStorage` key the app writes, and
 * the elapsed-time and formatting helpers are already pure. Nothing is mirrored
 * anywhere, so a widget cannot go out of step with the app's own idea of a timer.
 *
 * Registered in the root `index.js`, which is why `package.json` points `main`
 * at that file instead of straight at `expo-router/entry`.
 */
export async function widgetTaskHandler(props: WidgetTaskHandlerProps): Promise<void> {
  const { widgetInfo, widgetAction } = props;

  switch (widgetAction) {
    case 'WIDGET_ADDED':
    case 'WIDGET_UPDATE':
    case 'WIDGET_RESIZED': {
      const [bindings, timers] = await Promise.all([loadWidgetBindings(), loadTimers()]);
      const { widgetId, widgetName } = widgetInfo;
      await paintWidget(
        widgetId,
        snapshotForWidget(widgetId, variantOf(widgetName), bindings, timers)
      ).catch((error: unknown) => {
        console.warn('[time-since] failed to paint widget', widgetName, error);
      });
      break;
    }

    case 'WIDGET_CLICK': {
      if (props.clickAction !== RESTART_CLICK_ACTION) {
        // Opening the app and opening a timer are both handled natively by the
        // library's OPEN_APP and OPEN_URI actions, which never reach here.
        break;
      }

      const timerId = props.clickActionData?.timerId;
      if (typeof timerId !== 'string') {
        break;
      }

      // Read, restart and write the whole list, because that is how the app
      // stores it. The app re-reads the key whenever it comes back to the
      // foreground, so a restart tapped here is not overwritten by whatever
      // state a backgrounded app is still holding.
      const timers = await loadTimers();
      const now = Date.now();
      let restarted = false;
      const next = timers.map((timer) => {
        if (timer.id !== timerId) {
          return timer;
        }
        restarted = true;
        return applyRestart(timer, now);
      });

      if (!restarted) {
        break;
      }
      await saveTimers(next);
      // Every widget, not just the tapped one: several can show the same timer.
      await refreshAndroidWidgets();
      break;
    }

    case 'WIDGET_DELETED':
      await unbindWidget(widgetInfo.widgetId);
      await forgetWidget(widgetInfo.widgetId).catch((error: unknown) => {
        console.warn('[time-since] failed to forget widget', widgetInfo.widgetId, error);
      });
      break;
  }
}
