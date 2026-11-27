# Changelog

## 0.2.0

- Night mode, on by default: when the room goes dark the lit words turn a dim red (#822222) and the other letters almost black, and the corner widgets and At a Glance row turn the same red. Day comes back when the light does.
- The light sensor decides, at 5 lux like the stock Clock, or a time window (22:00 to 07:00) if you prefer. A tablet without a light sensor uses the window. Everything is in the new **Night** settings.
- The clock now asks for the **host.read** permission, to read the light sensor and which screensaver is on screen. It reads nothing else.
- Needs Kiosk Satellite 2026.11.6 or newer.

## 0.1.7

- Serbian, both alphabets: the grid is now 16×9, so SATI lights as one word and JE and I no longer run into DVADESET. Thanks to @PengBG, who found these and proposed the fix.
- Serbian, both alphabets: a native speaker checked the wording, so the README no longer marks it unverified. Thanks again to @PengBG.
