/// <reference types="node" />

import { readFileSync } from 'fs';
import { join } from 'path';

import { ICONS } from '@/components/app-icon';

/** Every code point in a font's Windows Unicode BMP character map (format 4). */
function codePointsIn(font: Buffer): Set<number> {
  const tables = font.readUInt16BE(4);
  let cmap = 0;
  for (let i = 0; i < tables; i += 1) {
    const record = 12 + i * 16;
    if (font.toString('latin1', record, record + 4) === 'cmap') {
      cmap = font.readUInt32BE(record + 8);
    }
  }

  const points = new Set<number>();
  for (let i = 0; i < font.readUInt16BE(cmap + 2); i += 1) {
    const map = cmap + font.readUInt32BE(cmap + 4 + i * 8 + 4);
    if (font.readUInt16BE(map) !== 4) {
      continue;
    }
    const segX2 = font.readUInt16BE(map + 6);
    for (let segment = 0; segment < segX2; segment += 2) {
      const end = font.readUInt16BE(map + 14 + segment);
      const start = font.readUInt16BE(map + 16 + segX2 + segment);
      for (let point = start; point <= end && point !== 0xffff; point += 1) {
        points.add(point);
      }
    }
  }
  return points;
}

// A code point the font does not have renders as an empty box with no error.
describe('app icons', () => {
  const points = codePointsIn(
    readFileSync(join(__dirname, '../../assets/fonts/Phosphor-Bold.ttf'))
  );

  it.each(Object.entries(ICONS))('%s has a glyph in the font', (_name, point) => {
    expect(points.has(point)).toBe(true);
  });

  it('reads the character map rather than accepting anything', () => {
    expect(points.has(0xf8ff)).toBe(false);
  });
});
