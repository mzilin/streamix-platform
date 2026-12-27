import json
import os
from pathlib import Path
import runpy
import subprocess
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import patch


selector = runpy.run_path(str(Path(__file__).with_name("select-builds.py")))
PROFILE = "services/accounts/profile"
DISCOVERY = "platform/core/discovery"
PROJECTS = {PROFILE, DISCOVERY}


class BuildSelectionTest(unittest.TestCase):
    def assert_selection(self, paths, *, libraries=False, services=(), platform=()):
        self.assertEqual(
            selector["select"](PROJECTS, paths),
            {
                "libraries": libraries,
                "services": list(services),
                "platform": list(platform),
            },
        )

    def assert_full_build(self, paths):
        self.assert_selection(paths, libraries=True, services=[PROFILE], platform=[DISCOVERY])

    def test_application_changes_select_only_that_application(self):
        source = f"{PROFILE}/src/main/java/Profile.java"
        self.assert_selection([source], services=[PROFILE])
        self.assert_selection([f"{PROFILE}/gradle/wrapper/gradle-wrapper.properties"], services=[PROFILE])
        self.assert_selection([f"{DISCOVERY}/gradle/wrapper/gradle-wrapper.properties"], platform=[DISCOVERY])

    def test_mixed_changes_select_both_applications(self):
        self.assert_selection(
            [f"{PROFILE}/src/main/resources/application.yml", f"{DISCOVERY}/build.gradle"],
            services=[PROFILE],
            platform=[DISCOVERY],
        )

    def test_shared_inputs_require_full_build(self):
        for path in (
            "libraries/settings.gradle",
            ".github/workflows/build.yml",
            ".github/actions/setup-java/action.yml",
            ".github/scripts/select-builds.py",
            ".github/scripts/changed_paths.py",
        ):
            with self.subTest(path=path):
                self.assert_full_build([path])

    def test_reusable_build_workflows_select_only_their_group(self):
        self.assert_selection([".github/workflows/build-services.yml"], services=[PROFILE])
        self.assert_selection([".github/workflows/build-platform.yml"], platform=[DISCOVERY])

    def test_build_matrix_uses_short_check_names_and_preserves_paths(self):
        self.assertEqual(
            selector["build_matrix"]([PROFILE, DISCOVERY]),
            [
                {"path": PROFILE, "name": "accounts-profile"},
                {"path": DISCOVERY, "name": "core-discovery"},
            ],
        )

    def test_reusable_workflow_and_project_changes_combine(self):
        workflow = ".github/workflows/build-platform.yml"
        self.assert_selection([workflow, f"{PROFILE}/build.gradle"], services=[PROFILE], platform=[DISCOVERY])
        self.assert_full_build([workflow, "libraries/build.gradle"])

    def test_independent_tooling_does_not_trigger_builds(self):
        for path in (
            ".github/workflows/spotless.yml",
            ".github/scripts/select-spotless.py",
            ".github/workflows/codecov.yml",
            ".github/scripts/test_select_builds.py",
            ".github/scripts/test_spotless.py",
            "codecov.yml",
            "gradle/coverage/jacoco.init.gradle",
            ".gitattributes",
            "build.gradle",
            "settings.gradle",
            "gradle/formatting/spotless.gradle",
            "gradle/formatting/eclipse-formatter.properties",
            "gradle/formatting/shared/extra.properties",
        ):
            with self.subTest(path=path):
                self.assert_selection([path])

    def test_root_wrapper_changes_select_libraries(self):
        for path in (
            "gradlew",
            "gradlew.bat",
            "gradle/wrapper/gradle-wrapper.jar",
            "gradle/wrapper/gradle-wrapper.properties",
            "gradle/wrapper/checksums/gradle.sha256",
        ):
            with self.subTest(path=path):
                self.assert_selection([path], libraries=True)
        self.assert_selection(["gradlew", f"{PROFILE}/build.gradle"], libraries=True, services=[PROFILE])

    def test_independent_tooling_does_not_override_other_changes(self):
        tooling = [".github/workflows/spotless.yml", "codecov.yml"]
        self.assert_selection([*tooling, f"{PROFILE}/build.gradle"], services=[PROFILE])
        self.assert_full_build([*tooling, "libraries/build.gradle"])

    def test_markdown_does_not_trigger_builds(self):
        markdown = [
            "README.md",
            "docs/architecture.md",
            "libraries/README.md",
            "libraries/contracts/kafka/USAGE.MD",
            "libraries/web-commons/src/test/resources/notes.md",
            f"{PROFILE}/src/test/resources/notes.md",
            f"{DISCOVERY}/README.md",
        ]
        self.assert_selection(markdown)
        self.assert_selection([*markdown, f"{PROFILE}/build.gradle"], services=[PROFILE])
        self.assert_full_build([*markdown, "libraries/web-commons/build.gradle"])

    def test_library_source_selects_full_build(self):
        self.assert_full_build(["libraries/contracts/kafka/src/main/avro/user/UserDeleted.avsc"])

    def test_deleted_source_still_selects_application(self):
        self.assert_selection([f"{PROFILE}/src/main/java/Deleted.java"], services=[PROFILE])

    def test_non_markdown_resources_trigger_builds(self):
        self.assert_selection([f"{PROFILE}/src/test/resources/config.yml"], services=[PROFILE])
        self.assert_full_build(["libraries/web-commons/src/test/resources/config.yml"])

    def test_new_application_is_discovered_and_selected(self):
        with TemporaryDirectory() as directory:
            root = Path(directory)
            new_application = root / "services/accounts/user"
            new_application.mkdir(parents=True)
            (new_application / "settings.gradle").touch()
            (new_application / "build.gradle").touch()
            projects = selector["discover_projects"](root)
            self.assertEqual(projects, {"services/accounts/user"})
            self.assertEqual(
                selector["select"](projects, ["services/accounts/user/settings.gradle"])["services"],
                ["services/accounts/user"],
            )

    def test_removed_application_is_skipped_and_rename_selects_current_project(self):
        removed = "services/accounts/obsolete/settings.gradle"
        self.assert_selection([removed])
        self.assert_selection([removed, f"{PROFILE}/settings.gradle"], services=[PROFILE])

    def test_unregistered_paths_skip_builds(self):
        paths = [
            "plans/roadmap.txt",
            "iac/main.tf",
            "unknown-root-file.txt",
            "gradle/unused.versions.toml",
            "services/accounts/notes.md",
            "platform/core/notes.md",
        ]
        self.assert_selection(paths)
        self.assert_selection([*paths, f"{PROFILE}/build.gradle"], services=[PROFILE])

    def test_empty_diff_skips_gradle(self):
        self.assert_selection([])

    def test_manual_run_builds_everything(self):
        with patch.dict(os.environ, {"GITHUB_EVENT_NAME": "workflow_dispatch"}):
            self.assert_full_build(selector["changed_paths"]())

    def test_pr_diff_uses_merge_base_and_preserves_both_rename_paths(self):
        paths, command = self.read_diff(
            "pull_request",
            {"pull_request": {"base": {"sha": "base"}, "head": {"sha": "head"}}},
            subprocess.CompletedProcess([], 0, stdout=b"services/old/settings.gradle\0services/new/settings.gradle\0"),
        )
        self.assertIn("base...head", command)
        self.assertIn("--no-renames", command)
        self.assertEqual(paths, ["services/old/settings.gradle", "services/new/settings.gradle"])

    def test_failed_push_diff_uses_full_build(self):
        paths, command = self.read_diff(
            "push",
            {"before": "old", "after": "new"},
            subprocess.CompletedProcess([], 128, stdout=b""),
        )
        self.assertEqual(command[-3:], ["old", "new", "--"])
        self.assert_full_build(paths)

    def read_diff(self, event_name, event, completed_diff):
        with TemporaryDirectory() as directory:
            event_file = Path(directory) / "event.json"
            event_file.write_text(json.dumps(event), encoding="utf-8")
            event_env = {"GITHUB_EVENT_NAME": event_name, "GITHUB_EVENT_PATH": str(event_file)}
            with patch.dict(os.environ, event_env), patch("subprocess.run", return_value=completed_diff) as git:
                paths = selector["changed_paths"]()
        return paths, git.call_args.args[0]
