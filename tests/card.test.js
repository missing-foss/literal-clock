// SPDX-License-Identifier: Apache-2.0
// The dashboard card: its template lights the letters the screensaver lights,
// every minute of the day, in every language and usage. The app draws the
// card, not these tests: they work out the template's expressions as the
// app's docs describe them.
'use strict';
const test = require('node:test');
const assert = require('node:assert');
const fs = require('node:fs');
const path = require('node:path');
const card = require('../tools/card.js');
const WordClock = require('../assets/clock/wordclock.js');

const manifest = JSON.parse(fs.readFileSync(path.join(__dirname, '..', 'kiosk-satellite-plugin.json'), 'utf8'));
const entry = manifest.dashboard.cards[0];
const setting = (key) => entry.settings.find((s) => s.key === key);
const DEFAULTS = Object.fromEntries(entry.settings.filter((s) => 'default' in s).map((s) => [s.key, s.default]));

// An expression of the template, worked out. The template keeps to the part
// of the language that reads the same in JavaScript, where a missing name
// throws instead of giving null: a misspelled one fails the test.
const FUNCTIONS = {
  floor: Math.floor, min: Math.min, len: (v) => v.length, contains: (v, x) => v.includes(x), alpha: (c, a) => c + '@' + a
};
const compiled = new Map();
function value(v, scope) {
  if (typeof v !== 'string' || v[0] !== '=') return v;
  if (!compiled.has(v)) compiled.set(v, new Function('scope', `with (scope) { return ${v.slice(1)}; }`));
  return compiled.get(v)(scope);
}
const SIZE = { w: 800, h: 360 };
const scopeOf = (config, hour, minute, dark = false, box = SIZE) =>
  ({ ...FUNCTIONS, config: { ...DEFAULTS, ...config }, skin: { dark, text: 'text' }, now: { hour, minute }, box });

// The operations drawn, repeats opened, with the values of `keys` worked out.
function drawn(ops, scope, keys, out = []) {
  for (const op of ops) {
    if (op.visible !== undefined && !value(op.visible, scope)) continue;
    if (op.type === 'repeat') {
      const items = value(op.items, scope);
      assert.ok(items.length <= 200, 'a repeat draws 200 items at most');
      items.forEach((item, index) => drawn(op.ops, { ...scope, [op.as]: item, index }, keys, out));
    } else {
      out.push(Object.fromEntries(['type', ...keys].filter((k) => k in op).map((k) => [k, value(op[k], scope)])));
    }
  }
  return out;
}
const ops = card.template.child.ops;
const all = ['text', 'x', 'y', 'size', 'weight', 'fill', 'cx', 'cy', 'r'];
const texts = (list) => list.filter((op) => op.type === 'text');
const dots = (list) => list.filter((op) => op.type === 'circle');
const LIT = 'text', UNLIT = 'text@0.17';

// Each entry of the Language setting with its language file and usage.
const faces = card.options.map(({ value: id }) => {
  const [language, variant] = id.split('.');
  return { id, language: card.languages.find((l) => l.id === language), variant: variant || null };
});

test('the packaged template is the one tools/card.js makes from the language files', () => {
  assert.strictEqual(fs.readFileSync(card.FILE, 'utf8'), card.text, 'run: node tools/card.js');
  assert.deepStrictEqual(JSON.parse(card.text), JSON.parse(JSON.stringify(card.template)));
  assert.strictEqual(path.join(__dirname, '..', 'assets', entry.template), card.FILE);
  assert.ok(Buffer.byteLength(card.text) <= 64 * 1024, 'the limit for a template');
  for (const [expression] of card.text.matchAll(/"=[^"]*"/g)) assert.ok(expression.length <= 2000, 'the limit for an expression');
});

test('the card in the manifest: its size when added, three settings and the app it needs', () => {
  assert.strictEqual(manifest.dashboard.cards.length, 1);
  assert.ok(manifest.capabilities.includes('dashboard.card'));
  assert.strictEqual(manifest.minAppVersion, '2026.12.3', 'the first version with cards');
  assert.deepStrictEqual(entry.size, { columns: 12, rows: 6 });
  assert.deepStrictEqual(entry.settings.map((s) => [s.key, s.type, s.default]),
    [['language', 'select', 'en'], ['lit_color', 'color', undefined], ['minute_dots', 'switch', true]]);
});

test('the Language setting offers every language and each of its usages', () => {
  assert.deepStrictEqual(setting('language').options, card.options);
  const wanted = card.languages.flatMap((l) => [l.id, ...(l.variants || []).map((v) => `${l.id}.${v.id}`)]);
  assert.deepStrictEqual(card.options.map((o) => o.value), wanted);
  assert.deepStrictEqual(card.languages.map((l) => l.name), manifest.settings.find((s) => s.key === 'language').options, 'the languages of the screensaver');
  assert.strictEqual(new Set(card.options.map((o) => o.label)).size, card.options.length, 'no two entries read the same');
  assert.ok(card.options.length <= 24, 'the limit for a list');
  for (const { label } of card.options) assert.ok(label.length <= 40, `${label}: the limit for an entry`);
});

test('every setting the template reads is one the card has', () => {
  const used = new Set([...card.text.matchAll(/config\.(\w+)/g)].map((m) => m[1]));
  assert.deepStrictEqual([...used].sort(), entry.settings.map((s) => s.key).sort());
});

for (const face of faces) {
  test(`${face.id}: the card lights the screensaver's letters, every minute of the day`, () => {
    const letters = face.language.grid.flatMap((row) => Array.from(row));
    const width = Array.from(face.language.grid[0]).length;
    let checked = 0;
    for (let hour = 0; hour < 24; hour++) {
      for (let minute = 0; minute < 60; minute++) {
        const want = WordClock.at(face.language, hour, minute, face.variant);
        const got = drawn(ops, scopeOf({ language: face.id }, hour, minute), ['text', 'fill']);
        const lit = (list) => list.map((op) => op.fill === LIT);
        assert.strictEqual(texts(got).map((op) => op.text).join(''), letters.join(''));
        assert.deepStrictEqual(lit(texts(got)), letters.map((_, i) => `${Math.floor(i / width)},${i % width}` in want.cells), `${hour}:${minute}`);
        assert.deepStrictEqual(lit(dots(got)), [0, 1, 2, 3].map((i) => i < want.dots), `${hour}:${minute}: dots`);
        checked++;
      }
    }
    assert.strictEqual(checked, 1440);
  });
}

test('the grid stays inside the card, in rows, as large as its size allows', () => {
  for (const face of faces) {
    const rows = face.language.grid.map((row) => Array.from(row)), width = rows[0].length;
    for (const box of [SIZE, { w: 190, h: 230 }, { w: 400, h: 100 }]) {
      for (const minute_dots of [true, false]) {
        const got = drawn(ops, scopeOf({ language: face.id, minute_dots }, 10, 47, false, box), all);
        const letters = texts(got), where = `${face.id} ${box.w}x${box.h} ${minute_dots}`;
        const pitch = letters[1].x - letters[0].x;
        letters.forEach((op, i) => {
          assert.ok(Math.abs(op.x - letters[0].x - (i % width) * pitch) < 1e-6 && Math.abs(op.y - letters[0].y - Math.floor(i / width) * pitch) < 1e-6, where);
        });
        // The same room on both sides, and none to spare one way or the other.
        const left = letters[0].x - pitch / 2, top = letters[0].y - pitch / 2;
        assert.ok(Math.abs(left - (box.w - letters.at(-1).x - pitch / 2)) < 1e-6 && Math.abs(top - (box.h - letters.at(-1).y - pitch / 2)) < 1e-6, where);
        const margin = minute_dots ? 0.6 : 0.1;
        assert.ok(Math.abs(Math.min(left, top) / pitch - margin) < 1e-6, where);
        assert.strictEqual(dots(got).length, minute_dots ? 4 : 0, where);
        if (!minute_dots) continue;
        // Clockwise from the top left, each in the margin beside a corner.
        const side = dots(got).map((d) => [Math.sign(d.cx - box.w / 2), Math.sign(d.cy - box.h / 2)]);
        assert.deepStrictEqual(side, [[-1, -1], [1, -1], [1, 1], [-1, 1]], where);
        for (const d of dots(got)) {
          assert.ok(d.cx - d.r > 0 && d.cx + d.r < box.w && d.cy - d.r > 0 && d.cy + d.r < box.h, where);
          assert.ok(Math.abs(d.cx - box.w / 2) - d.r > box.w / 2 - left, `${where}: beside the letters`);
        }
      }
    }
  }
});

test('the letters: the system font, centred in their cells and smaller than them; the dots large enough to see', () => {
  for (const face of faces) {
    const got = drawn(ops, scopeOf({ language: face.id }, 10, 47), [...all, 'font', 'align', 'baseline']);
    const letters = texts(got), pitch = letters[1].x - letters[0].x;
    for (const op of letters) {
      assert.deepStrictEqual([op.font, op.align, op.baseline], ['system', 'center', 'middle'], face.id);
      assert.ok(op.size > pitch / 2 && op.size < pitch * 0.9, `${face.id}: letters of ${op.size / pitch} of a cell`);
    }
    for (const d of dots(got)) assert.ok(d.r > pitch / 20, `${face.id}: dots of ${d.r / pitch} of a cell`);
  }
});

test('the colours: the dashboard\'s text colour or the chosen one, and fainter letters on a dark dashboard', () => {
  const fills = (config, dark) => [...new Set(drawn(ops, scopeOf(config, 10, 47, dark), all).map((op) => op.fill))].sort();
  assert.deepStrictEqual(fills({}, false), [LIT, UNLIT]);
  assert.deepStrictEqual(fills({}, true), [LIT, 'text@0.15']);
  assert.deepStrictEqual(fills({ lit_color: 'amber' }, false), ['amber', UNLIT], 'words and dots');
  const letters = texts(drawn(ops, scopeOf({}, 10, 47), all));
  for (const op of letters) assert.strictEqual(op.weight === 'semibold', op.fill === LIT, 'the lit words are heavier');
});
