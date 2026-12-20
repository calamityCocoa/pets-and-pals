#!/usr/bin/env python3
"""Pulls just the self-test reports (and, if asked, the pictures) from a CI run.

Usage: fetch.py <run id | branch> [--sheets] [--flagged] [--out DIR]
  default: prints each version's report (a few hundred bytes each)
  --flagged: also saves the pictures the analyzer flagged
  --sheets:  also saves the contact sheets (one overview picture per screenshot group)
Needs the gh CLI. Saves pictures under DIR (default selftest-out/ci-<run>).
"""
import base64
import json
import os
import re
import subprocess
import sys

REPO = os.environ.get("PNP_REPO", "calamityCocoa/pets-and-pals")
args = [a for a in sys.argv[1:] if not a.startswith("--")]
want_sheets = "--sheets" in sys.argv
want_flagged = "--flagged" in sys.argv
out_dir = None
if "--out" in sys.argv:
    out_dir = sys.argv[sys.argv.index("--out") + 1]
    args.remove(out_dir)


def gh(path):
    return subprocess.run(["gh", "api", path], check=True, capture_output=True, text=True).stdout


target = args[0] if args else "alpha"
if target.isdigit():
    run_id = target
else:
    runs = json.loads(gh(f"repos/{REPO}/actions/workflows/build.yml/runs?branch={target}&per_page=1"))
    run_id = str(runs["workflow_runs"][0]["id"])
out_dir = out_dir or f"selftest-out/ci-{run_id}"
jobs = json.loads(gh(f"repos/{REPO}/actions/runs/{run_id}/jobs?per_page=100"))["jobs"]
for job in sorted(jobs, key=lambda j: j["name"]):
    if not job["name"].startswith("selftest"):
        continue
    if job["status"] != "completed":
        print(f"## {job['name']}: still {job['status']}\n")
        continue
    log = gh(f"repos/{REPO}/actions/jobs/{job['id']}/logs")
    # strip the timestamps GitHub puts in front of each line
    log = re.sub(r"^\d{4}-\d\d-\d\dT[\d:.]+Z ", "", log, flags=re.M)
    m = re.search(r"=== REPORT (\S+) ===\n(.*?)=== END REPORT ===", log, re.S)
    print(m.group(2).strip() if m and m.group(2).strip() else f"## {job['name']}: no report ({job['conclusion']})")
    print()
    for kind, wanted in (("SHEET", want_sheets), ("FLAGGED", want_flagged)):
        if not wanted:
            continue
        for name, data in re.findall(rf"=== {kind} (\S+) ===\n(\S+)\n=== END ===", log):
            path = os.path.join(out_dir, kind.lower(), name.replace("/", "-"))
            os.makedirs(os.path.dirname(path), exist_ok=True)
            open(path, "wb").write(base64.b64decode(data))
            print(f"  saved {path}")
