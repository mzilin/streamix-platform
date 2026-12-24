import os
from pathlib import Path
import runpy
from tempfile import TemporaryDirectory
import unittest
from unittest.mock import Mock, patch


selector = runpy.run_path(str(Path(__file__).with_name("select-spotless.py")))
select_files = selector["select_files"]
select_for_event = selector["select_for_event"]


class SpotlessSelectionTest(unittest.TestCase):
    def test_only_changed_existing_formatter_targets_are_selected(self):
        java = "services/accounts/profile/src/main/java/Profile.java"
        library = "libraries/example/src/test/java/ExampleTest.java"
        gradle = "platform/core/discovery/build.gradle"
        eligible = [java, library, gradle]
        skipped = [
            ".gitattributes",
            "gradle/formatting/eclipse-formatter.properties",
            "services/accounts/profile/src/main/resources/application.yml",
            "services/accounts/profile/src/test/resources/Fixture.java",
            "services/accounts/profile/build/generated/src/main/java/Generated.java",
            "services/accounts/profile/.gradle/generated.gradle",
            "README.md",
        ]
        unchanged = "services/accounts/profile/src/main/java/Unchanged.java"
        deleted = "services/accounts/profile/src/main/java/Deleted.java"
        with TemporaryDirectory() as directory:
            root = Path(directory)
            for path in [*eligible, *skipped, unchanged]:
                file = root / path
                file.parent.mkdir(parents=True, exist_ok=True)
                file.touch()

            self.assertEqual(select_files([*eligible, *skipped, deleted], root), sorted(eligible))
            self.assertEqual(select_files(skipped, root), [])
            self.assertEqual(select_files([], root), [])

    def test_manual_run_checks_all_targets_without_reading_a_diff(self):
        diff = Mock()
        with patch.dict(os.environ, {"GITHUB_EVENT_NAME": "workflow_dispatch"}), patch.dict(
            select_for_event.__globals__, {"changed_paths": diff}
        ):
            self.assertEqual(select_for_event(), ("all", []))
        diff.assert_not_called()

    def test_shared_policy_change_checks_all_targets(self):
        for path in (
            ".gitattributes",
            "build.gradle",
            "settings.gradle",
            "gradlew",
            "gradlew.bat",
            "gradle/wrapper/gradle-wrapper.jar",
            "gradle/wrapper/gradle-wrapper.properties",
            "gradle/formatting/spotless.gradle",
            "gradle/formatting/eclipse-formatter.properties",
            "gradle/formatting/shared/extra.properties",
        ):
            with self.subTest(path=path):
                diff = Mock(return_value=[path, "services/accounts/profile/src/main/java/Profile.java"])
                with patch.dict(os.environ, {"GITHUB_EVENT_NAME": "pull_request"}), patch.dict(
                    select_for_event.__globals__, {"changed_paths": diff}
                ):
                    self.assertEqual(select_for_event(), ("all", []))

    def test_ordinary_changes_use_only_selected_files(self):
        source = "services/accounts/profile/src/main/java/Profile.java"
        for files, expected in (([source], "changed"), ([], "none")):
            with self.subTest(files=files):
                diff = Mock(return_value=[source, "README.md"])
                filtered_files = Mock(return_value=files)
                with patch.dict(os.environ, {"GITHUB_EVENT_NAME": "push"}), patch.dict(
                    select_for_event.__globals__, {"changed_paths": diff, "select_files": filtered_files}
                ):
                    self.assertEqual(select_for_event(), (expected, files))
                filtered_files.assert_called_once_with([source, "README.md"])

    def test_missing_diff_fails_before_formatting(self):
        diff = Mock(return_value=None)
        with patch.dict(os.environ, {"GITHUB_EVENT_NAME": "pull_request"}), patch.dict(
            select_for_event.__globals__, {"changed_paths": diff}
        ):
            with self.assertRaisesRegex(SystemExit, "Cannot determine which files"):
                select_for_event()
