/// <reference types="jest" />

import type { Timer } from '@/types/timer';
import { snapshotFor, snapshotForWidget, unboundSnapshot } from '@/widgets/widget-snapshot';

const timer: Timer = {
  id: 'a',
  label: 'Quit smoking',
  color: '#A2181B',
  startDateTime: '2026-01-01T00:00:00.000Z',
  createdAt: '2026-01-01T00:00:00.000Z',
  isRunning: true,
  runningSince: '2026-01-02T00:00:00.000Z',
  accumulatedMs: 5000,
  order: 0,
  notificationsEnabled: false,
  format: ['time', 'days'],
  categoryId: null,
  restarts: [],
};

describe('snapshotFor', () => {
  it('describes a running timer', () => {
    expect(snapshotFor(timer, 'restart')).toEqual({
      v: 1,
      variant: 'restart',
      timerId: 'a',
      label: 'Quit smoking',
      color: '#A2181B',
      ink: '#FFFFFF',
      format: ['days', 'time'],
      runningSinceMs: Date.parse('2026-01-02T00:00:00.000Z'),
      accumulatedMs: 5000,
    });
  });

  it('keeps a stopped timer stopped', () => {
    const stopped = { ...timer, isRunning: false, runningSince: null, accumulatedMs: -9000 };
    expect(snapshotFor(stopped, 'standard')).toMatchObject({
      runningSinceMs: null,
      accumulatedMs: -9000,
    });
  });

  it('never passes on a value that is not a finite number', () => {
    const broken = { ...timer, runningSince: 'not a date', accumulatedMs: NaN };
    expect(snapshotFor(broken, 'standard')).toMatchObject({
      runningSinceMs: null,
      accumulatedMs: 0,
    });
  });
});

describe('unboundSnapshot', () => {
  it('has no timer', () => {
    expect(unboundSnapshot('transparent-dark')).toMatchObject({
      v: 1,
      variant: 'transparent-dark',
      timerId: null,
      runningSinceMs: null,
      accumulatedMs: 0,
    });
  });
});

describe('snapshotForWidget', () => {
  const bindings = { '7': { timerId: 'a' }, '8': { timerId: 'deleted' } };

  it('follows the binding', () => {
    expect(snapshotForWidget(7, 'standard', bindings, [timer]).timerId).toBe('a');
  });

  it('falls back to the placeholder when unbound or the timer is gone', () => {
    expect(snapshotForWidget(8, 'standard', bindings, [timer]).timerId).toBeNull();
    expect(snapshotForWidget(9, 'standard', bindings, [timer]).timerId).toBeNull();
  });
});
