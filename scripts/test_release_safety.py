"""Regression guards for immutable SlimeGlue CI and Java-only release packaging."""

from pathlib import Path
import re
import unittest


ROOT = Path(__file__).resolve().parents[1]
WORKFLOW = ROOT / ".github" / "workflows" / "gradle.yml"


class ReleaseSafetyTest(unittest.TestCase):
    @classmethod
    def setUpClass(cls):
        cls.workflow = WORKFLOW.read_text(encoding="utf-8")

    def test_actions_token_is_read_only(self):
        self.assertRegex(self.workflow, r"(?m)^permissions:\s*\n\s+contents: read\s*$")
        self.assertNotRegex(self.workflow, r"(?m)^\s+contents: write\s*$")

    def test_no_implicit_or_destructive_release_publication(self):
        # Build jobs may run on master, tags or manual dispatch, but none may
        # create, upload, replace or delete a published GitHub release asset.
        self.assertNotRegex(self.workflow, r"(?i)\bgh\s+release\s+(?:create|upload|delete|edit)\b")
        self.assertNotIn("--clobber", self.workflow)
        self.assertNotIn("softprops/action-gh-release", self.workflow)

    def test_build_artifact_remains_raw_versioned_java21_jar(self):
        self.assertIn('OUTPUT_NAME: "SF_SlimeGlue1.0.8.jar"', self.workflow)
        self.assertIn("archive: false", self.workflow)
        self.assertIn("actions/upload-artifact@", self.workflow)
        self.assertIn("if-no-files-found: error", self.workflow)
        self.assertIn("if max_major == 0 or max_major > 65:", self.workflow)
        self.assertIn("version = '1.0.8'", (ROOT / "build.gradle").read_text(encoding="utf-8"))
        self.assertIn("-PpaperApiVersion=1.21.11-R0.1-SNAPSHOT", self.workflow)
        self.assertIn("-PpaperTargetJvm=21", self.workflow)

    def test_stable_263_compiles_without_replacing_supported_baselines(self):
        self.assertIn("26.2.build.112-stable", self.workflow)
        self.assertIn("26.3.build.270-stable", self.workflow)
        self.assertNotIn("26.3-rc-3.build.1-alpha", self.workflow)
        self.assertIn("Verify Paper 1.21.11 / Java 21 baseline", self.workflow)

    def test_cargo_keeps_shop_guards_without_loading_claim_plugins(self):
        main = ROOT / "src/main"
        for path in main.rglob("*"):
            if path.suffix in (".java", ".yml"):
                with self.subTest(path=path.name):
                    self.assertNotRegex(path.read_text(encoding="utf-8"), r"(?i)towny|worldguard|CargoBoundary")
        package = main / "java/com/xzavier0722/mc/plugin/slimeglue"
        cargo = (package / "listener/SlimefunCompListener.java").read_text(encoding="utf-8")
        self.assertIn("ignoreCancelled = true", cargo)
        self.assertIn("manager.cargoUnavailable()", cargo)
        self.assertIn("handler.canCargoAccessBlock(target)", cargo)
        hikari = (package / "module/QuickShopHikariModule.java").read_text(encoding="utf-8")
        self.assertIn("ContainerBlocks.partner(location)", hikari)
        self.assertIn("allowed(null, location)", hikari)

    def test_release_guard_is_executed_in_ci(self):
        self.assertIn("python3 -m unittest discover -s scripts -p 'test_release_safety.py' -v", self.workflow)
        self.assertIn("workflow_dispatch:", self.workflow)
        self.assertIn("pull_request:", self.workflow)


class ExplicitPublisherTest(unittest.TestCase):
    def test_separate_explicit_publisher_retains_read_only_build(self):
        w = (ROOT / ".github/workflows/publish-release.yml").read_text(encoding="utf-8")
        for required in ("workflow_dispatch:", "inputs.publish == true", "refs/heads/master", "expected_source_sha", "build_run_id", "skip-decompress: true", "verify_release_candidate.py receipt", "verify_release_candidate.py jar", "--verify-tag", "HTTP 404", 'cmp "dist/$OUTPUT_NAME"'):
            self.assertIn(required, w)
        self.assertNotIn("--clobber", w)
        for required in ("workflow_run:", "github.event.workflow_run.event == 'push'", "github.event.workflow_run.head_branch == 'master'", "github.event.workflow_run.conclusion == 'success'", "github.event.workflow_run.head_repository.full_name == github.repository", "contains(github.event.workflow_run.head_commit.message, '[release-slimeglue-1.0.8]')", "git log -1 --format=%B | grep -Fq '[release-slimeglue-1.0.8]'", "github.event.workflow_run.head_sha || inputs.expected_source_sha", "github.event.workflow_run.id || inputs.build_run_id"):
            self.assertIn(required, w)

    def test_receipt_and_jar_reject_wrong_source_and_digest(self):
        import hashlib
        import sys
        import tempfile
        import zipfile
        sys.path.insert(0, str(ROOT / "scripts"))
        from verify_release_candidate import receipt, verify_jar
        source = "a" * 40
        repo = "wickidcow/SF_SlimeGlue"
        name = "SF_SlimeGlue1.0.8.jar"
        run = dict(id=1, path=".github/workflows/gradle.yml", event="push", head_branch="master", head_sha=source, status="completed", conclusion="success", head_repository={"full_name": repo})
        a = dict(id=2, name=name, expired=False, digest="sha256:"+"b"*64, size_in_bytes=42, workflow_run={"head_sha":source})
        self.assertEqual(receipt(run, {"artifacts":[a]}, repo, source, "1", name), (2, "b"*64, 42))
        for bad in ({"event":"pull_request"}, {"head_sha":"c"*40}, {"conclusion":"failure"}, {"path":".github/workflows/other.yml"}):
            with self.assertRaises(ValueError):
                receipt({**run, **bad}, {"artifacts":[a]}, repo, source, "1", name)
        with self.assertRaises(ValueError):
            receipt(run, {"artifacts":[a,a]}, repo, source, "1", name)
        with tempfile.TemporaryDirectory() as folder:
            p = Path(folder) / name
            with zipfile.ZipFile(p, "w") as z:
                z.writestr("plugin.yml", "name: SlimeGlue\nversion: '1.0.8'\n")
                z.writestr("com/xzavier0722/mc/plugin/slimeglue/SlimeGlue.class", bytes.fromhex("cafebabe00000041"))
            data = p.read_bytes()
            digest = hashlib.sha256(data).hexdigest()
            verify_jar(p, digest, len(data), "1.0.8")
            for args in (("0"*64, len(data), "1.0.8"), (digest, len(data)+1, "1.0.8"), (digest, len(data), "1.0.4")):
                with self.assertRaises(ValueError):
                    verify_jar(p, *args)


if __name__ == "__main__":
    unittest.main()
