"""Select changed files for the standalone Spotless check."""

import json
import os
from pathlib import Path
import re

from changed_paths import changed_paths


SPOTLESS_JAVA_SOURCE = re.compile(r"(?:[^/]+/)*src/[^/]+/java/(?:[^/]+/)*[^/]+\.java")
SPOTLESS_POLICY_FILES = {
    ".gitattributes",
    "build.gradle",
    "settings.gradle",
    "gradlew",
    "gradlew.bat",
}
SPOTLESS_POLICY_DIRS = ("gradle/formatting/", "gradle/wrapper/")


def select_files(paths, root=Path(".")):
    files = set()
    for path in paths:
        group, _, relative = path.partition("/")
        if group in ("services", "platform", "libraries"):
            if {"build", ".gradle"}.intersection(relative.split("/")[:-1]):
                continue
            if not (relative.endswith(".gradle") or SPOTLESS_JAVA_SOURCE.fullmatch(relative)):
                continue
        else:
            continue

        if (root / path).is_file():
            files.add(path)
    return sorted(files)


def select_for_event():
    if os.environ["GITHUB_EVENT_NAME"] == "workflow_dispatch":
        return "all", []

    paths = changed_paths()
    if paths is None:
        raise SystemExit("Cannot determine which files to check with Spotless")
    if any(path in SPOTLESS_POLICY_FILES or path.startswith(SPOTLESS_POLICY_DIRS) for path in paths):
        return "all", []

    files = select_files(paths)
    return ("changed" if files else "none"), files


if __name__ == "__main__":
    mode, files = select_for_event()
    with open(os.environ["GITHUB_OUTPUT"], "a") as output:
        print(f"mode={mode}", file=output)
        print(f"files={json.dumps(files)}", file=output)
