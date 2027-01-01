import createIconSet from '@expo/vector-icons/createIconSet';
import { Platform, StyleSheet, View, useWindowDimensions } from 'react-native';

/**
 * Every icon the app draws, by what it means rather than what it looks like,
 * mapped to its code point in Phosphor's Bold font, with Phosphor's own name for
 * it alongside (browse them at phosphoricons.com).
 *
 * One set on iPhone, Android and the web. Swapping a glyph is a one-line change
 * here; the code points are listed in the `style.css` of `@phosphor-icons/web`.
 * `app-icon.test.ts` checks each against the font, because one the font does not
 * have draws an empty box rather than failing the build.
 */
export const ICONS = {
  add: 0xe3d4, // plus
  close: 0xe4f6, // x
  checkmark: 0xe182, // check
  reorder: 0xeae2, // dots-six-vertical
  /** The disclosure indicator on a row that opens another screen. iOS and web only. */
  disclosure: 0xe13a, // caret-right

  settings: 0xe270, // gear
  appearance: 0xe6c8, // palette
  category: 0xe478, // tag
  widgets: 0xe464, // squares-four
  data: 0xe1de, // database
  info: 0xe2ce, // info
  'source-code': 0xe1bc, // code

  theme: 0xe18c, // circle-half
  clock: 0xe19a, // clock
  calendar: 0xe7b4, // calendar-dots
  haptics: 0xe4d8, // vibrate

  share: 0xe408, // share-network
  import: 0xe20c, // download-simple
  trash: 0xe4a6, // trash
  reset: 0xe038, // arrow-counter-clockwise

  restart: 0xe036, // arrow-clockwise
  play: 0xe3d0, // play
  stop: 0xe46c, // stop
  edit: 0xe3b4, // pencil-simple
  format: 0xe492, // timer
  stats: 0xe150, // chart-bar
  notifications: 0xe0ce, // bell
  trophy: 0xe67e, // trophy

  none: 0xe32c, // minus-circle

  'widget-standard': 0xe45e, // square
  'widget-transparent': 0xe69a, // selection
  'widget-restart': 0xe094, // arrows-clockwise
} as const;

const Phosphor = createIconSet(
  ICONS,
  'PhosphorBold',
  require('../../assets/fonts/Phosphor-Bold.ttf')
);

/** `dot` is a plain filled circle, tinted with a category's colour. */
export type AppIconName = keyof typeof ICONS | 'dot';

type Props = {
  name: AppIconName;
  size?: number;
  color: string;
  /**
   * Grows with the system text size on iOS, the way an icon set beside text
   * does under Dynamic Type, up to `MAX_ICON_SCALE`. For icons that sit next to
   * a label; leave it off for icons inside a fixed shape (a button face, a
   * checkbox, a swatch), which would outgrow it. Android keeps icons at a fixed
   * size, as Material does.
   */
  scaleWithText?: boolean;
};

/** How far a text-following icon may grow: twice its size, where 3× text is possible. */
const MAX_ICON_SCALE = 2;

/** A decorative icon: whatever it sits in carries the accessible label. */
export function AppIcon({ name, size: baseSize = 24, color, scaleWithText = false }: Props) {
  const { fontScale } = useWindowDimensions();
  const size =
    scaleWithText && Platform.OS === 'ios'
      ? baseSize * Math.min(Math.max(fontScale, 1), MAX_ICON_SCALE)
      : baseSize;

  return (
    // The font draws glyphs as text, so Android needs the descendants hidden as
    // well, or TalkBack reads the glyph's private-use character.
    <View
      style={[styles.box, { width: size, height: size }]}
      aria-hidden
      importantForAccessibility="no-hide-descendants">
      {name === 'dot' ? (
        <View style={[styles.dot, { backgroundColor: color }]} />
      ) : (
        <Phosphor name={name} size={size} color={color} />
      )}
    </View>
  );
}

const styles = StyleSheet.create({
  box: {
    alignItems: 'center',
    justifyContent: 'center',
  },
  dot: {
    width: '100%',
    height: '100%',
    borderRadius: 999,
  },
});
