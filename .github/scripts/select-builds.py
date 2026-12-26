"""Select independent Gradle builds from a GitHub Actions event."""

import json
import os
from pathlib import Path

from changed_paths import changed_paths


APPLICATIONS = ("services", "platform")
SHARED_BUILD_CI_FILES = {
    ".github/actions/setup-java/action.yml",
    ".github/scripts/changed_paths.py",
    ".github/scripts/select-builds.py",
    ".github/workflows/build.yml",
}
BUILD_WORKFLOW_GROUPS = {
    ".github/workflows/build-services.yml": "services",
    ".github/workflows/build-platform.yml": "platform",
}


def discover_projects(root=Path(".")):
    projects = set()
    for group in APPLICATIONS:
        for settings in (root / group).glob("*/*/settings.gradle"):
            projects.add(settings.parent.relative_to(root).as_posix())
        for build in (root / group).glob("*/*/build.gradle"):
            if build.parent.relative_to(root).as_posix() not in projects:
                raise SystemExit(f"Missing settings.gradle in {build.parent}")
    return projects


def select(projects, paths):
    full_build = paths is None
    selected = set()
    selected_groups = set()
    for path in paths or []:
        if path.lower().endswith(".md"):
            continue

        if path in SHARED_BUILD_CI_FILES:
            full_build = True
        elif path in BUILD_WORKFLOW_GROUPS:
            selected_groups.add(BUILD_WORKFLOW_GROUPS[path])
        elif path in ("gradlew", "gradlew.bat") or path.startswith("gradle/wrapper/"):
            selected_groups.add("libraries")
        elif path.startswith("libraries/"):
            full_build = True
        else:
            parts = path.split("/", 3)
            if len(parts) == 4:
                project = "/".join(parts[:3])
                if project in projects:
                    selected.add(project)

    outputs = {"libraries": full_build or "libraries" in selected_groups}
    for group in APPLICATIONS:
        candidates = projects if full_build or group in selected_groups else selected
        outputs[group] = sorted(p for p in candidates if p.startswith(group + "/"))
    return outputs


def build_matrix(projects):
    return [{"path": path, "name": path.split("/", 1)[1].replace("/", "-")} for path in projects]


if __name__ == "__main__":
    paths = changed_paths()
    if paths is None and os.environ["GITHUB_EVENT_NAME"] != "workflow_dispatch":
        print("::warning::Diff unavailable. Running all builds.")
    selection = select(discover_projects(), paths)
    for group in APPLICATIONS:
        selection[f"{group}_matrix"] = build_matrix(selection[group])
    with open(os.environ["GITHUB_OUTPUT"], "a") as output:
        for name, value in selection.items():
            print(f"{name}={json.dumps(value)}", file=output)
    print(json.dumps(selection, indent=2))
