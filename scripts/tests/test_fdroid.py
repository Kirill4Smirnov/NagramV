import json
import os
import runpy
import subprocess
import tempfile
import unittest
from pathlib import Path
from unittest.mock import patch


REPO = runpy.run_path(str(Path(__file__).resolve().parents[1] / "fdroid-repo"))


def index(code):
    return {
        "repo": {"address": REPO["URL"]},
        "packages": {REPO["PACKAGE"]: {
            "metadata": {"preferredSigner": REPO["SIGNERS"]["app"].lower()},
            "versions": {"digest": {"manifest": {"versionCode": code}}},
        }},
    }


class FDroidTest(unittest.TestCase):
    def test_same_or_older_build_is_rejected(self):
        for code in (1, 2):
            with self.assertRaisesRegex(SystemExit, "NAGRAMV_VERSION_CODE"):
                REPO["check_update"](index(2), code)

    def test_replacing_apk_signer_is_rejected(self):
        current = index(2)
        current["packages"][REPO["PACKAGE"]]["metadata"]["preferredSigner"] = "00" * 32
        with self.assertRaisesRegex(SystemExit, "certificate"):
            REPO["check_update"](current, 3)

    def test_two_releases_keep_branch_history_and_replace_apk(self):
        with tempfile.TemporaryDirectory() as folder, patch.dict(os.environ, {
            "GIT_ALLOW_PROTOCOL": "file", "GIT_CONFIG_GLOBAL": os.devnull,
            "GIT_AUTHOR_NAME": "Test", "GIT_AUTHOR_EMAIL": "test@example.org",
            "GIT_COMMITTER_NAME": "Test", "GIT_COMMITTER_EMAIL": "test@example.org",
        }):
            target = Path(folder) / "target.git"
            subprocess.run(["git", "init", "--bare", "-q", target], check=True)
            for code in (2, 3):
                public = Path(folder) / str(code)
                repo = public / "repo"
                repo.mkdir(parents=True)
                (public / "README.md").write_text("test")
                (repo / "index-v2.json").write_text(json.dumps(index(code)))
                (repo / f"{code}.apk").write_text("test")
                REPO["publish"](public, code, "1.0", target.as_uri())
            git = REPO["output"]
            self.assertEqual(git("git", "branch", "--format=%(refname:short)", cwd=target), "fdroid")
            self.assertEqual(git("git", "rev-list", "--count", "fdroid", cwd=target), "2")
            self.assertEqual(git("git", "ls-tree", "-r", "--name-only", "fdroid", cwd=target).splitlines(),
                             ["README.md", "repo/3.apk", "repo/index-v2.json"])

    def test_readme_uses_pinned_url(self):
        self.assertIn(REPO["LINK"], (REPO["ROOT"] / "README.md").read_text())
