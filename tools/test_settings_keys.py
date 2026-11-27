#!/usr/bin/env python3
"""The settings the plugin's Java reads are the ones the manifest declares.

A renamed key or a reworded option would otherwise pass every other test,
and the plugin would quietly fall back to its defaults.
"""
import json
import re
import unittest
from pathlib import Path

root = Path(__file__).resolve().parents[1]


def java_sources():
    return '\n'.join(p.read_text(encoding='utf-8') for p in sorted((root / 'src').rglob('*.java')))


def manifest_settings():
    manifest = json.loads((root / 'kiosk-satellite-plugin.json').read_text(encoding='utf-8'))
    return {setting['key']: setting for setting in manifest['settings']}


class SettingsKeys(unittest.TestCase):
    def test_every_key_read_is_declared(self):
        read = set(re.findall(r'settings\.get\("(\w+)"\)', java_sources()))
        self.assertTrue({'litColor', 'nightMode', 'nightBy', 'nightLux', 'nightLitColor'} <= read, read)
        self.assertEqual(sorted(read - set(manifest_settings())), [])

    def test_every_option_compared_is_offered(self):
        compared = re.findall(r'"([^"]+)"\.equals\(settings\.get\("(\w+)"\)\)', java_sources())
        self.assertIn(('Time window', 'nightBy'), compared)
        settings = manifest_settings()
        for option, key in compared:
            self.assertIn(option, settings[key].get('options', []), key)

    def test_a_renamed_key_is_caught(self):
        # The control: the check above can fail.
        read = set(re.findall(r'settings\.get\("(\w+)"\)', 'settings.get("nightLuxx")'))
        self.assertNotEqual(sorted(read - set(manifest_settings())), [])


if __name__ == '__main__':
    unittest.main()
