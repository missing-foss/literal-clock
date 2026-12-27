# Changelog

## 0.3.0

- **Word Clock**, a card for native dashboards: the same grid of letters, one language per card, in the dashboard's own text colour. Its settings are Language, Lit words and Minute dots. It draws once a minute.
- The plugin now asks for the **dashboard.card** permission, which lets it bring the card.
- Needs Kiosk Satellite 2026.12.3 or newer.
- Language carousel: Home Assistant's **Screensaver next slide** and **Screensaver previous slide** buttons change the language, on Kiosk Satellite 2026.12.34 and newer. The language stays for at least one full **Change every** period, then the carousel goes on from there.
- Polish (Polski): *Jest kwadrans po trzeciej*, *wpół do czwartej*, *za pięć czwarta*, with each hour in the form its sentence needs, on a 16×12 grid. Not yet checked by a native speaker: the README marks it unverified, and corrections are welcome as an issue.
- Greek (Ελληνικά): *Η ώρα είναι τρεις και τέταρτο*, written in capitals without accents, on a 16×9 grid. Not yet checked by a native speaker: the README marks it unverified, and corrections are welcome as an issue.

## 0.2.0

- Night mode, on by default: when the room goes dark the lit words turn a dim red (#822222) and the other letters almost black, and the corner widgets and At a Glance row turn the same red. Day comes back when the light does.
- The light sensor decides, at 5 lux like the stock Clock, or a time window (22:00 to 07:00) if you prefer. A tablet without a light sensor uses the window. Everything is in the new **Night** settings.
- The clock now asks for the **host.read** permission, to read the light sensor and which screensaver is on screen. It reads nothing else.
- Needs Kiosk Satellite 2026.11.6 or newer.

## 0.1.7

- Serbian, both alphabets: the grid is now 16×9, so SATI lights as one word and JE and I no longer run into DVADESET. Thanks to @PengBG, who found these and proposed the fix.
- Serbian, both alphabets: a native speaker checked the wording, so the README no longer marks it unverified. Thanks again to @PengBG.
