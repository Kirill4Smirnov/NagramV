import unittest
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MAIN = ROOT / "TMessagesProj/src/main"
ANDROID = "{http://schemas.android.com/apk/res/android}"


class AndroidIntegrationTest(unittest.TestCase):
    def test_contacts_use_the_fork_application_id(self):
        properties = dict(line.split("=", 1) for line in (ROOT / "gradle.properties").read_text().splitlines()
                          if line and not line.startswith("#") and "=" in line)
        package = properties["APP_PACKAGE"]
        self.assertEqual(package, "dev.nagramv.app")
        xml = MAIN / "res/xml"
        for name in ("auth", "sync_contacts"):
            account = ET.parse(xml / f"{name}.xml").getroot()
            self.assertEqual(account.get(ANDROID + "accountType"), package)
        intent = ET.parse(xml / "auth_menu.xml").find(".//intent")
        self.assertEqual(intent.get(ANDROID + "targetPackage"), package)
        manifest = ET.parse(MAIN / "AndroidManifest.xml")
        types = {data.get(ANDROID + "mimeType") for data in manifest.iter("data")}
        for kind in ET.parse(xml / "contacts.xml").iter("ContactsDataKind"):
            mime = kind.get(ANDROID + "mimeType")
            self.assertIn(f"vnd.{package}.android.", mime)
            self.assertIn(mime, types)
