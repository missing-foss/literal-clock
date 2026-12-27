<p align="center"><img src="assets/icon.png" width="128" alt="Literal Clock icon"></p>

<p align="center"><a href="https://ko-fi.com/missingfoss"><img src="https://img.shields.io/badge/Ko--fi-support-FF5E5B?logo=kofi&logoColor=white" alt="Support on Ko-fi"></a></p>

# Literal Clock

A word clock for [Kiosk Satellite](https://github.com/jxlarrea/kiosk-satellite), as a screensaver and as a card on native dashboards: a grid of letters where the words that tell the time light up, "IT IS TWENTY PAST FOUR", with four corner dots for the minutes in between.

<!-- screenshots:start -->
## Screenshots

<p align="center"><img src="docs/screenshots/english.webp" alt="Literal Clock at 10:47. Every setting at its default"><br><sub>Every setting at its default</sub></p>

<table>
<tr><td width="50%" valign="top"><img src="docs/screenshots/francais.webp" alt="Literal Clock at 10:47. Language: Français"><br><sub>Language: Français</sub></td><td width="50%" valign="top"><img src="docs/screenshots/deutsch.webp" alt="Literal Clock at 10:47. Language: Deutsch · Quarter hours: viertel vier, dreiviertel vier"><br><sub>Language: Deutsch · Quarter hours: viertel vier, dreiviertel vier</sub></td></tr>
<tr><td width="50%" valign="top"><img src="docs/screenshots/nederlands.webp" alt="Literal Clock at 10:47. Language: Nederlands"><br><sub>Language: Nederlands</sub></td><td width="50%" valign="top"><img src="docs/screenshots/espanol.webp" alt="Literal Clock at 10:47. Language: Español"><br><sub>Language: Español</sub></td></tr>
<tr><td width="50%" valign="top"><img src="docs/screenshots/portugues-brasil.webp" alt="Literal Clock at 10:47. Language: Português · Portugal or Brazil: Brasil (quinze, para as)"><br><sub>Language: Português · Portugal or Brazil: Brasil (quinze, para as)</sub></td><td width="50%" valign="top"><img src="docs/screenshots/italiano.webp" alt="Literal Clock at 10:47. Language: Italiano"><br><sub>Language: Italiano</sub></td></tr>
<tr><td width="50%" valign="top"><img src="docs/screenshots/srpski-latinica.webp" alt="Literal Clock at 10:47. Language: Srpski (latinica)"><br><sub>Language: Srpski (latinica)</sub></td><td width="50%" valign="top"><img src="docs/screenshots/srpski-cirilica.webp" alt="Literal Clock at 10:47. Language: Српски (ћирилица)"><br><sub>Language: Српски (ћирилица)</sub></td></tr>
<tr><td width="50%" valign="top"><img src="docs/screenshots/zh-hans.webp" alt="Literal Clock at 10:47. Language: 简体中文"><br><sub>Language: 简体中文</sub></td><td width="50%" valign="top"><img src="docs/screenshots/custom-colours.webp" alt="Literal Clock at 10:47. Lit letters: #FFC872 · Unlit letters: #1D2B45 · Background: #0B1426"><br><sub>Lit letters: #FFC872 · Unlit letters: #1D2B45 · Background: #0B1426</sub></td></tr>
<tr><td width="50%" valign="top"><img src="docs/screenshots/smaller-no-dots.webp" alt="Literal Clock at 10:47. Size: 60 % · Minute dots: off"><br><sub>Size: 60 % · Minute dots: off</sub></td><td width="50%" valign="top"><img src="docs/screenshots/carousel.webp" alt="Literal Clock, animated. Language carousel: on · Change every: 5 minutes · Carousel languages: English, Français, Deutsch"><br><sub>Language carousel: on · Change every: 5 minutes · Carousel languages: English, Français, Deutsch</sub></td></tr>
<tr><td colspan="2" align="center"><img src="docs/screenshots/small-screen.webp" width="480" alt="Literal Clock at 10:47. 960 × 480 screen · Every setting at its default"><br><sub>960 × 480 screen · Every setting at its default</sub></td></tr>
</table>

All at 10:47, with Slow drift off; every other setting at its default. Regenerate with `python3 tools/screenshots.py`.
<!-- screenshots:end -->

## Languages

| Language | Grid | Usage choices |
|---|---|---|
| English | 11×10 | |
| Français | 11×10 | |
| Deutsch | 11×10 | *viertel nach drei, viertel vor vier* (default) or *viertel vier, dreiviertel vier* |
| Nederlands | 11×10 | |
| Italiano | 11×12 | *mezzogiorno, mezzanotte* (default) or *sono le dodici* |
| Español | 11×11 | *son las tres* (default) or *son las tres en punto* |
| Português † | 16×9 | *Portugal (um quarto, menos)* (default) or *Brasil (quinze, para as)* |
| Polski † | 16×12 | |
| Srpski (latinica) | 16×9 | |
| Српски (ћирилица) | 16×9 | |
| Ελληνικά † | 16×9 | |
| 简体中文 | 6×6 | *一刻, 三刻* (default), *四十五分* or *差五分* |

† Unverified: the wording still waits for a native speaker's check. If you speak the language, please [open an issue](../../issues) with corrections.

For Ελληνικά, these are the sentences to check first:

1. **Η ΩΡΑ ΕΙΝΑΙ** opens every sentence. Would **ΕΙΝΑΙ** alone read better?
2. **On the hour**, the bare hour (Η ΩΡΑ ΕΙΝΑΙ ΤΡΕΙΣ). Should **ΑΚΡΙΒΩΣ** follow?
3. **:25 and :35**: ΚΑΙ ΕΙΚΟΣΙ ΠΕΝΤΕ and ΠΑΡΑ ΕΙΚΟΣΙ ΠΕΝΤΕ.
4. **Noon and midnight**: ΔΩΔΕΚΑ for both, with no ΜΕΣΗΜΕΡΙ or ΜΕΣΑΝΥΧΤΑ.
5. **ΕΠΤΑ, ΟΚΤΩ, ΕΝΝΕΑ**: the formal forms, not ΕΦΤΑ, ΟΧΤΩ, ΕΝΝΙΑ.

For Polski, these are the sentences to check first:

1. **JEST** opens every sentence, the "to" forms too (JEST ZA PIĘĆ CZWARTA). Should those drop it?
2. **:25**: DWADZIEŚCIA PIĘĆ PO TRZECIEJ. Or ZA PIĘĆ WPÓŁ DO CZWARTEJ?
3. **:35**: ZA DWADZIEŚCIA PIĘĆ CZWARTA. Or PIĘĆ PO WPÓŁ DO CZWARTEJ?
4. **The hours after PO and after WPÓŁ DO** share one form, -EJ (PO TRZECIEJ, WPÓŁ DO CZWARTEJ), lit in the same cells.
5. **Noon and midnight**: DWUNASTA for both, with no POŁUDNIE or PÓŁNOC.

A language is data, not code: a grid, the words as cells, and a sentence for each five minutes. [Adding a language](docs/adding-a-language.md) says how.

## Settings

Under **Plugin Manager → Literal Clock**:

- **Language**, and that language's usage choice, if it has one;
- **Language carousel**: several languages in turn, in the order of the **Carousel languages** list (a language listed twice shows twice as often), changing every five minutes, on the hour or at midnight (**Change every**, one hour by default), with a short fade. On Kiosk Satellite 2026.12.34 and newer, Home Assistant's **Screensaver next slide** and **Screensaver previous slide** buttons step through the list: the language they bring stays for at least one full **Change every** period, then the carousel goes on from there at its usual times. Each language keeps its own usage choice. Off, or with no language in the list, **Language** applies;
- **Lit letters**, **Unlit letters** and **Background** colours;
- **Minute dots**: the corner dots, one for each minute past the five-minute step, clockwise from the top left;
- **Size**: how much of the screen the clock fills;
- **Slow drift**: moves the clock a little each minute, round a small circle once an hour.

Under **Night**:

- **Night mode**, on by default: at night the clock takes its night colours, and the corner widgets and At a Glance row take the night colour of the lit words;
- **Decide by**: **Light sensor** (night at or below **Dark below**, 5 lux by default, and day again above it by a quarter, as the stock Clock does) or **Time window** (**From** 22:00 **To** 07:00 by default). A tablet without a light sensor uses the time window;
- **Night: lit words**, **Night: unlit letters** and **Night: background**: #822222, #1A0A0A and black by default.

Kiosk Satellite's own Night mode belongs to its Clock screensaver alone, by design: it isn't reported to plugin screensavers, so **Decide by** is what decides.

Choose **Literal Clock** under **Screensaver → Screensaver mode**. Kiosk Satellite decides when the screensaver shows; the clock redraws once a minute and does nothing in between. The letters use the system font, so no font is shipped.

### The dashboard card

On a native dashboard, choose **Add card** and pick **Word Clock**. It is added 12 columns wide and 6 rows high, and the letters are as large as the card allows. Each card has its own settings, apart from the screensaver's:

- **Language**: one per card. A language's other usages are entries of the same list, such as *Português (Brasil)*;
- **Lit words**: the dashboard's text colour by default, or a colour of your choice, for the dots too;
- **Minute dots**: on by default. Without them the letters are a little larger.

A smaller card has smaller letters. For reading close by, 6 columns by 4 rows is enough for the grids 11 letters wide, 8 by 4 for those 16 wide (8 by 5 for Polski) and 4 by 3 for 简体中文; from across a room, keep 12 by 6. The card has no carousel (add a card per language instead) and no Night mode: its colours follow the dashboard. A tap does what the card's own **Tap** setting says. The letters use the system font from Kiosk Satellite 2026.12.37, and the font of the dashboard's skin before that.

## Requirements

Android 7.0 or newer, on any device where Kiosk Satellite can show a screensaver. (An Echo Dot running Kiosk Satellite has no screen, so no screensaver.) Kiosk Satellite 2026.12.3 or newer.

## Installation

### Community Plugins (Recommended)

Literal Clock is listed in [Community Plugins](https://kiosksatellite.com/plugins/). Use the button below to open it in your Kiosk Satellite and install it.

[![Install in Kiosk Satellite](https://kiosksatellite.com/img/badges/plugin-add.svg)](https://kiosksatellite.com/redirect/plugin/?repository=missing-foss/literal-clock)

Or search for `Literal Clock` in **Settings > Plugin Manager > Browse plugins** in Kiosk Satellite.

### Manual

1. Open **Settings > Plugin Manager** in Kiosk Satellite and turn on **Enable Plugins**.
2. Choose **Add plugin**, paste `https://github.com/missing-foss/literal-clock` and choose **Preview**.
3. Review the plugin and choose **Trust and install**.

### From a ZIP

For testing, build the ZIP (below) and use **Plugin Manager → Developer Tools → Install from ZIP**. Each CI run also keeps the package as its `literal-clock-plugin` artifact; the downloaded file installs as it is, without unzipping.

## Data

Literal Clock sends no data anywhere and makes no network request. Besides its own files, it reads the light sensor and which screensaver is on screen, for Night mode; that is why it asks for the **host.read** permission. It reads nothing else through it.

## Develop

You need Python 3, JDK 17 or newer, Node.js 18 or newer, and an Android SDK with a platform and build-tools (`ANDROID_HOME` set).

```sh
python3 tools/test.py                            # every test
python3 tools/build.py --android-platform 35     # dist/literal-clock-<version>.zip
```

The build also writes the ZIP's SBOM beside it, `literal-clock-<version>.zip.cdx.json` (CycloneDX 1.7, by `tools/sbom.py`), and `SHA256SUMS` over both. Nothing third-party goes into the ZIP, so the SBOM lists the plugin alone, with the ZIP's SHA-256. It fails if the ZIP gains an entry that `tools/sbom.py` doesn't name as the plugin's own (each code file, the card and the icon by name, and the language files under `assets/clock/languages/`): a new file has to be looked at there, and listed in the SBOM if it isn't the plugin's own.

`tools/test.py` runs:

- the plugin against the SDK;
- the clock for every minute of the day in every language and usage, against the reviewed sentences in `tests/expected/`;
- the card's template, against the screensaver, for every minute of the day in every language and usage;
- the build tools' own tests.

`tools/screenshots.py` renders the Screenshots above from `assets/clock/` at a fixed time, and rewrites their captions from the settings each shot uses. It needs Chromium (or Chrome) and ffmpeg with libwebp; run it again when the face changes.

The screensaver itself is `assets/clock/`: an HTML page, with `wordclock.js` turning a time into lit cells. The Java plugin publishes the page with its settings, and decides when it is night (`NightRule.java`).

The card is `assets/cards/word-clock.json`, a template Kiosk Satellite draws itself. `node tools/card.js` writes it from the language files; run it again when one of them changes, or the tests fail.

The icon's source is `art/icon.svg`. Render it with `rsvg-convert -w 256 -h 256 art/icon.svg -o assets/icon.png` (it needs the DejaVu Sans Bold font).

## Support

Literal Clock is free. If it keeps good time on your wall and you'd like to support its development, you can on [Ko-fi](https://ko-fi.com/missingfoss).

## Licence

[Apache-2.0](LICENSE), as the plugin template and SDK it builds on.
