import subprocess
import tempfile
import unittest
from pathlib import Path


SCRIPT = Path(__file__).resolve().parents[1] / "telegram"


class TelegramSyncTest(unittest.TestCase):
    def run_command(self, *args, code=0):
        result = subprocess.run(args, cwd=self.root, capture_output=True, text=True)
        self.assertEqual(result.returncode, code, result.stdout + result.stderr)
        return result.stdout

    def git(self, *args):
        return self.run_command("git", *args).strip()

    def commit(self, message):
        self.git("add", ".")
        self.git("commit", "-qm", message)
        return self.git("rev-parse", "HEAD")

    def setUp(self):
        temp = tempfile.TemporaryDirectory()
        self.addCleanup(temp.cleanup)
        self.root = Path(temp.name)
        self.git("init", "-q", "-b", "main")
        self.git("config", "user.name", "Test")
        self.git("config", "user.email", "test@example.org")
        self.git("config", "commit.gpgSign", "false")
        self.props = self.root / "gradle.properties"
        self.props.write_text("APP_VERSION_NAME=1.0\nAPP_VERSION_CODE=1\n")
        self.schema = self.root / "TMessagesProj/src/main/java/org/telegram/tgnet/TLRPC.java"
        self.schema.parent.mkdir(parents=True)
        self.schema.write_text("public static final int LAYER = 1;\n")
        self.base = self.commit("update to 1.0")
        self.git("switch", "-c", "official")
        self.props.write_text("APP_VERSION_NAME=1.1\nAPP_VERSION_CODE=2\n")
        self.release = self.commit("update to 1.1")
        self.git("update-ref", "refs/remotes/telegram/master", self.release)
        self.git("switch", "main")
        (self.root / "feature").write_text("local")
        self.fork = self.commit("feature")

    def test_merge_advances_base_only_after_commit(self):
        self.assertIn("update to 1.1", self.run_command(SCRIPT, "list"))
        self.run_command(SCRIPT, "start", self.release[:10])
        self.assertEqual(self.git("rev-parse", "HEAD"), self.fork)
        self.assertEqual(self.git("branch", "--show-current"), "sync/telegram-" + self.release[:12])
        self.run_command(SCRIPT, "check")
        self.commit("merge release")
        self.assertIn(self.release[:12], self.run_command(SCRIPT, "check"))
        self.assertEqual(self.git("rev-parse", "main"), self.fork)
        self.run_command(SCRIPT, "start", self.release, code=1)

    def test_conflict_preview_and_abort(self):
        self.props.write_text("APP_VERSION_NAME=local\nAPP_VERSION_CODE=1\n")
        before = self.commit("change version locally")
        preview = self.run_command(SCRIPT, "preview", self.release)
        self.assertIn("gradle.properties", preview)
        self.assertEqual(self.git("status", "--porcelain"), "")
        self.assertEqual(self.git("rev-parse", "HEAD"), before)
        self.run_command(SCRIPT, "start", self.release, code=1)
        self.run_command(SCRIPT, "check", code=1)
        self.git("merge", "--abort")
        self.assertEqual(self.git("status", "--porcelain"), "")

    def test_rejects_old_or_unrelated_target_and_dirty_tree(self):
        for revision in (self.base, self.fork, "--help-me"):
            self.run_command(SCRIPT, "start", revision, code=2 if revision.startswith("-") else 1)
        (self.root / "untracked").touch()
        self.run_command(SCRIPT, "start", self.release, code=1)
        self.assertEqual(self.git("branch", "--show-current"), "main")

    def test_rejects_different_submodule_revision(self):
        path = "library with spaces"
        self.git("update-index", "--add", "--cacheinfo", f"160000,{self.base},{path}")
        ref = self.git("write-tree")
        commit = self.git("commit-tree", ref, "-p", self.release, "-m", "add module")
        self.git("update-ref", "refs/remotes/telegram/master", commit)
        self.git("commit", "-qm", "record module")
        self.git("merge", "--no-ff", "--no-commit", commit)
        self.run_command(SCRIPT, "check")
        self.git("update-index", "--cacheinfo", f"160000,{self.release},{path}")
        self.run_command(SCRIPT, "check", code=1)

    def test_checks_api_layer_and_version(self):
        self.run_command(SCRIPT, "check")
        self.schema.write_text("public static final int LAYER = 2;\n")
        self.run_command(SCRIPT, "check", code=1)
        self.git("restore", str(self.schema))
        self.props.write_text("APP_VERSION_NAME=1.0\nAPP_VERSION_CODE=42\n")
        self.run_command(SCRIPT, "check", code=1)
