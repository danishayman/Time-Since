import { DEFAULT_COLOR, contrastingTextColor } from '@/constants/palette';
import type { WidgetBindings } from '@/store/storage';
import type { Timer, TimerFormat } from '@/types/timer';
import { DEFAULT_FORMAT, normalizeFormat } from '@/utils/format-duration';
import type { WidgetVariant } from '@/widgets/widget-variants';

/**
 * Everything the native widget needs to paint itself, and to keep counting on
 * its own afterwards: timestamps rather than a formatted string. Serialised to
 * JSON for the `TimeSinceWidget` module, which stores it, so the shape is shared
 * with the Kotlin side and `v` has to change if it ever does.
 */
export type WidgetSnapshot = {
  v: 1;
  variant: WidgetVariant;
  /** `null` paints the "Hold to choose a timer" placeholder. */
  timerId: string | null;
  label: string;
  color: string;
  /** Text and icons on `color`. */
  ink: string;
  format: TimerFormat;
  runningSinceMs: number | null;
  accumulatedMs: number;
};

export function snapshotFor(timer: Timer, variant: WidgetVariant): WidgetSnapshot {
  const runningSinceMs = timer.runningSince === null ? NaN : Date.parse(timer.runningSince);
  return {
    v: 1,
    variant,
    timerId: timer.id,
    label: timer.label,
    color: timer.color,
    ink: contrastingTextColor(timer.color),
    format: normalizeFormat(timer.format),
    // `JSON.stringify` would turn `NaN` into `null` anyway; doing it here keeps
    // the value honest for anything reading the object itself.
    runningSinceMs: Number.isFinite(runningSinceMs) ? runningSinceMs : null,
    accumulatedMs: Number.isFinite(timer.accumulatedMs) ? timer.accumulatedMs : 0,
  };
}

/** For a widget with no timer chosen, or whose timer has been deleted. */
export function unboundSnapshot(variant: WidgetVariant): WidgetSnapshot {
  return {
    v: 1,
    variant,
    timerId: null,
    label: '',
    color: DEFAULT_COLOR,
    ink: contrastingTextColor(DEFAULT_COLOR),
    format: DEFAULT_FORMAT,
    runningSinceMs: null,
    accumulatedMs: 0,
  };
}

/** The snapshot for one placed widget, going by what it is currently bound to. */
export function snapshotForWidget(
  widgetId: number,
  variant: WidgetVariant,
  bindings: WidgetBindings,
  timers: Timer[]
): WidgetSnapshot {
  const binding = bindings[String(widgetId)];
  const timer = binding && timers.find((candidate) => candidate.id === binding.timerId);
  return timer ? snapshotFor(timer, variant) : unboundSnapshot(variant);
}
