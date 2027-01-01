import { Platform, type PressableAndroidRippleConfig } from 'react-native';

/** Android answers a touch with a ripple; everywhere else the caller fills or fades. */
export const HAS_RIPPLE = Platform.OS === 'android';

export function ripple(
  color: string,
  config?: Omit<PressableAndroidRippleConfig, 'color'>
): PressableAndroidRippleConfig | undefined {
  return HAS_RIPPLE ? { color, ...config } : undefined;
}
