#!/usr/bin/env node
// SPDX-License-Identifier: Apache-2.0
// Writes assets/cards/word-clock.json, the dashboard card's template, from the
// screensaver's own language files (assets/clock/languages/). Run it again when
// a language file changes; tests/card.test.js fails until then.
//
//     node tools/card.js
//
// The card runs no code: a template draws text from lists and expressions
// (Kiosk Satellite's docs/dashboard-cards.md). So each language goes in as
// data, with the cells its words light worked out here, and the expressions
// only pick the step and the hour. An expression holds 2000 characters at most
// and a repeat draws 200 items at most, so the data is plain JSON beside them.
'use strict';
const fs = require('node:fs');
const path = require('node:path');
const WordClock = require('../assets/clock/wordclock.js');

const root = path.join(__dirname, '..');
const languagesDir = path.join(root, 'assets', 'clock', 'languages');
const read = (id) => JSON.parse(fs.readFileSync(path.join(languagesDir, id + '.json'), 'utf8'));
const languages = read('index').map((entry) => read(entry.id));

// In cells: the margin round the letters, where the corner dots sit; the margin
// without the dots; a letter's size and a dot's radius.
const MARGIN = 0.6, BARE_MARGIN = 0.1, LETTER = 0.72, DOT = 0.1;

const HOUR = /^@(this|next)(?:\.(\w+))?$/;

// A usage of a language as data: `steps`, one per five minutes, each with the
// cells of its fixed words and then, for each hour it names, the hour form's
// place in `hours` and 1 for the coming hour; `hours`, for each form, the
// cells of every hour. Cells are numbered along the rows and kept as text,
// ",3,4,", which a template can search.
function usage(language, variant) {
  const lang = WordClock.withVariant(language, variant);
  const width = Array.from(lang.grid[0]).length;
  const cells = (ids) => ',' + ids.flatMap((id) => lang.words[id].flatMap(([row, column, count]) =>
    Array.from({ length: count }, (_, i) => row * width + column + i))).join(',') + ',';
  const forms = Object.keys(lang.hours);
  const steps = lang.steps.map((step) => {
    const hours = step.map((token) => HOUR.exec(token)).filter(Boolean)
      .map((m) => [forms.indexOf(m[2] || 'name'), m[1] === 'next' ? 1 : 0]);
    if (hours.length > 2) throw new Error(`${lang.id}: a step names more than two hours`);
    return [cells(step.filter((token) => !HOUR.test(token))), ...hours];
  });
  return { steps, hours: forms.map((form) => lang.hours[form].map(cells)) };
}

// The entries of the card's Language setting: each language, then each of its
// other usages, named without the examples a usage gives in brackets.
const options = languages.flatMap((language) => [
  { value: language.id, label: language.name },
  ...(language.variants || []).map((v) => ({
    value: `${language.id}.${v.id}`, label: `${language.name} (${v.name.replace(/ \(.*\)$/, '')})`
  }))
]);

const LIT = 'config.lit_color ? config.lit_color : skin.text';
const UNLIT = 'alpha(skin.text, skin.dark ? 0.15 : 0.17)';
const hourCells = (n) =>
  `(step[${n}] ? use.hours[step[${n}][0]][(now.hour + step[${n}][1]) % len(use.hours[step[${n}][0]])] : '')`;

const data = {
  grids: Object.fromEntries(languages.map((language) => {
    const grid = language.grid.map((row) => Array.from(row));
    return [language.id, { w: grid[0].length, h: grid.length, letters: grid.flat() }];
  })),
  usages: Object.fromEntries(options.map(({ value }) => {
    const [id, variant] = value.split('.');
    return [value, { grid: id, ...usage(languages.find((l) => l.id === id), variant || null) }];
  }))
};

// A repeat over one item names a value for what is inside it.
const named = (as, value, ops) => ({ type: 'repeat', as, items: Array.isArray(value) ? value : `=[${value}]`, ops });

// The drawing has no view box, so box.w and box.h are the room there is and one
// drawing fits every grid: a cell is as large as the card allows.
const drawing =
  named('clock', [data], [
    named('use', 'clock.usages[config.language]', [
      named('grid', 'clock.grids[use.grid]', [
        named('margin', `config.minute_dots ? ${MARGIN} : ${BARE_MARGIN}`, [
          named('cell', 'min(box.w / (grid.w + 2 * margin), box.h / (grid.h + 2 * margin))', [
            named('step', 'use.steps[floor(now.minute / 5)]', [
              named('lit', `step[0] + ${hourCells(1)} + ${hourCells(2)}`, [
                { type: 'repeat', as: 'letter', items: '=grid.letters', ops: [{
                  type: 'text', text: '=letter',
                  x: '=box.w / 2 + (index % grid.w - (grid.w - 1) / 2) * cell',
                  y: '=box.h / 2 + (floor(index / grid.w) - (grid.h - 1) / 2) * cell',
                  size: `=${LETTER} * cell`, font: 'system', align: 'center', baseline: 'middle',
                  weight: "=contains(lit, ',' + index + ',') ? 'semibold' : 'regular'",
                  fill: `=contains(lit, ',' + index + ',') ? (${LIT}) : ${UNLIT}`
                }] }
              ])
            ]),
            // The corner dots, clockwise from the top left.
            { type: 'repeat', as: 'corner', visible: '=config.minute_dots', items: [[-1, -1], [1, -1], [1, 1], [-1, 1]], ops: [{
              type: 'circle',
              cx: `=box.w / 2 + corner[0] * (grid.w + ${MARGIN}) / 2 * cell`,
              cy: `=box.h / 2 + corner[1] * (grid.h + ${MARGIN}) / 2 * cell`,
              r: `=${DOT} * cell`,
              fill: `=now.minute % 5 > index ? (${LIT}) : ${UNLIT}`
            }] }
          ])
        ])
      ])
    ])
  ]);

const template = { type: 'box', padding: 8, child: { type: 'vector', ops: [drawing] } };

const FILE = path.join(root, 'assets', 'cards', 'word-clock.json');
// One line per grid and per usage, which keeps a change to a language readable.
const text = JSON.stringify(template)
  .replace(/"(?:grids|usages)":\{/g, '$&\n')
  .replace(/\},(?="[\w.-]+":\{"(?:w|grid)":)/g, '},\n') + '\n';
if (require.main === module) {
  fs.mkdirSync(path.dirname(FILE), { recursive: true });
  fs.writeFileSync(FILE, text);
  console.log(`${path.relative(process.cwd(), FILE)}: ${Buffer.byteLength(text)} bytes`);
}
module.exports = { FILE, text, template, languages, options };
