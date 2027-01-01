import { requireNativeModule } from 'expo';

import type { WidgetSnapshot } from '@/widgets/widget-snapshot';

type TimeSinceWidgetModule = {
  render: (widgetId: number, snapshotJson: string) => Promise<void>;
  forget: (widgetId: number) => Promise<void>;
};

/**
 * The native painter in `modules/time-since-widget`. It exists on Android only,
 * so like the widget library this file is reached only from behind the guard in
 * `platform.ts`.
 *
 * Looked up on each call rather than at module scope: this file is loaded while
 * the app boots, and `requireNativeModule` throws when the module is missing, so
 * a widget problem would stop the app from opening. Inside an async function it
 * is a rejection the callers already handle.
 */
function nativeModule(): TimeSinceWidgetModule {
  return requireNativeModule<TimeSinceWidgetModule>('TimeSinceWidget');
}

export async function paintWidget(widgetId: number, snapshot: WidgetSnapshot): Promise<void> {
  await nativeModule().render(widgetId, JSON.stringify(snapshot));
}

export async function forgetWidget(widgetId: number): Promise<void> {
  await nativeModule().forget(widgetId);
}
