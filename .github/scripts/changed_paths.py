import json
import os
from pathlib import Path
import subprocess


def changed_paths():
    event_name = os.environ["GITHUB_EVENT_NAME"]
    if event_name not in {"pull_request", "push"}:
        return None

    event = json.loads(Path(os.environ["GITHUB_EVENT_PATH"]).read_text(encoding="utf-8"))
    if event_name == "pull_request":
        pr = event["pull_request"]
        revisions = [f"{pr['base']['sha']}...{pr['head']['sha']}"]
    else:
        revisions = [event["before"], event["after"]]

    diff = subprocess.run(
        ["git", "diff", "--name-only", "--no-renames", "-z", *revisions, "--"],
        stdout=subprocess.PIPE,
    )
    if diff.returncode:
        return None
    return [os.fsdecode(path) for path in diff.stdout.split(b"\0") if path]
