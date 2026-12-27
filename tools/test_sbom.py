"""Check the plugin ZIP's SBOM: the plugin alone, and closed to anything else."""
import hashlib
import json
import re
import tempfile
import unittest
import zipfile
from pathlib import Path

import sbom

MANIFEST = {'id': 'literal-clock', 'version': '0.3.0', 'license': 'Apache-2.0'}


class SbomTests(unittest.TestCase):
    def setUp(self):
        self.temp = tempfile.TemporaryDirectory()
        self.addCleanup(self.temp.cleanup)
        self.package = Path(self.temp.name) / 'literal-clock-0.3.0.zip'

    def zip(self, *names):
        with zipfile.ZipFile(self.package, 'w') as archive:
            for name in names:
                archive.writestr(name, b'x')

    def test_the_plugin_alone_with_its_hash_beside_the_zip(self):
        self.zip('kiosk-satellite-plugin.json', 'plugin.jar', 'LICENSE', 'assets/icon.png', 'assets/clock/index.html',
                 'assets/clock/wordclock.js', 'assets/clock/languages/sr-Latn.json', 'assets/clock/languages/index.json')
        out = sbom.write(self.package, MANIFEST)
        self.assertEqual(out.name, 'literal-clock-0.3.0.zip.cdx.json')
        bom = json.loads(out.read_text(encoding='utf-8'))
        self.assertEqual((bom['bomFormat'], bom['specVersion']), ('CycloneDX', '1.7'))
        plugin = bom['metadata']['component']
        self.assertEqual((plugin['name'], plugin['version']), ('literal-clock', '0.3.0'))
        self.assertEqual(plugin['licenses'], [{'license': {'id': 'Apache-2.0'}}])
        self.assertEqual(plugin['hashes'], [{'alg': 'SHA-256', 'content': hashlib.sha256(self.package.read_bytes()).hexdigest()}])
        self.assertEqual(bom['components'], [], 'nothing third-party, said')

    def test_an_entry_not_the_plugins_own_fails(self):
        self.zip('kiosk-satellite-plugin.json', 'plugin.jar', 'LICENSE', 'lib/other.jar')
        with self.assertRaisesRegex(SystemExit, 'lib/other.jar'):
            sbom.write(self.package, MANIFEST)
        self.assertFalse(self.package.with_name(self.package.name + '.cdx.json').exists())

    def test_a_new_file_under_assets_fails_until_it_is_looked_at(self):
        for name in ('assets/clock/some.woff2', 'assets/clock/lib.js', 'assets/clock/languages/lib.js',
                     'assets/clock/languages/sub/de.json'):
            with self.subTest(name=name):
                self.zip('kiosk-satellite-plugin.json', 'plugin.jar', 'LICENSE', 'assets/clock/index.html', name)
                with self.assertRaisesRegex(SystemExit, re.escape(name)):
                    sbom.write(self.package, MANIFEST)

    def test_a_manifest_without_a_version_or_licence_fails(self):
        self.zip('kiosk-satellite-plugin.json', 'plugin.jar', 'LICENSE')
        for missing in ('version', 'license'):
            with self.subTest(missing=missing):
                manifest = {k: v for k, v in MANIFEST.items() if k != missing}
                with self.assertRaisesRegex(SystemExit, missing):
                    sbom.write(self.package, manifest)


if __name__ == '__main__':
    unittest.main()
