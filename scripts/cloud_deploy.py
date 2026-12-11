#!/usr/bin/env python3
"""
Apexsions Zero-Lag Cloud Build & Pull Helper.

Offloads Maven builds & 24MB+ JAR transfers to GitHub Actions so the local
laptop never compiles Java or uploads large JARs over local bandwidth.

Usage:
  python scripts/cloud_deploy.py status
  python scripts/cloud_deploy.py trigger [changed|all|ApexsionsCore|...] [--no-deploy]
  python scripts/cloud_deploy.py pull [ApexsionsCore|all]
"""

import json
import re
import subprocess
import sys
import time
import urllib.error
import urllib.request
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
sys.path.insert(0, str(ROOT / "scripts"))
from panel_lite import load_config, PterodactylAPI

ALL_PLUGINS = [
    "ApexsionsCore",
    "ApexsionsChat",
    "ApexsionsEconomy",
    "ApexsionsBattlepass",
    "ApexsionsShop",
    "ApexsionsMedia",
    "ApexsionsCustomEnchants",
    "ApexsionsCrates",
    "ApexsionsFishing",
]
REPO = "Nueeva/Apexsions"
WORKFLOW_FILE = "build.yml"


def _get_gh_token() -> str:
    url = subprocess.check_output(["git", "remote", "get-url", "origin"], cwd=ROOT, text=True).strip()
    m = re.search(r"://[^:]+:([^@]+)@github\.com/", url)
    if m:
        return m.group(1)
    raise RuntimeError("GitHub token not found in git remote origin URL. Set GH_TOKEN or configure origin.")


def _gh_api(method: str, path: str, payload=None):
    token = _get_gh_token()
    data = json.dumps(payload).encode("utf-8") if payload is not None else None
    req = urllib.request.Request(
        f"https://api.github.com/repos/{REPO}{path}",
        data=data,
        headers={
            "Authorization": f"Bearer {token}",
            "Accept": "application/vnd.github+json",
            "User-Agent": "ApexsionsCloudDeploy/1.0",
        },
        method=method,
    )
    with urllib.request.urlopen(req, timeout=30) as resp:
        raw = resp.read().decode("utf-8")
        return json.loads(raw) if raw else {}


def _raznar_api() -> PterodactylAPI:
    cfg = load_config()
    return PterodactylAPI(cfg["panel_url"], cfg["api_key"], cfg["server_id"])


def cmd_status():
    runs = _gh_api("GET", f"/actions/workflows/{WORKFLOW_FILE}/runs?per_page=3").get("workflow_runs", [])
    print("=== GitHub Actions Recent Cloud Builds ===")
    for r in runs:
        print(
            f"  #{r['run_number']} [{r['status']}/{r.get('conclusion') or 'running'}] "
            f"{r['event']} ({r['head_branch']} @ {r['head_sha'][:7]}) - {r['html_url']}"
        )

    api = _raznar_api()
    res = api.get_resources()["attributes"]
    mem_mb = round(res["resources"]["memory_bytes"] / 1048576, 1)
    cpu = round(res["resources"]["cpu_absolute"], 2)
    up_h = round(res["resources"]["uptime"] / 3600000, 2)
    print(f"\n=== Raznar Live ({api.server_id}) ===")
    print(f"  State: {res['current_state']} | RAM: {mem_mb} MB | CPU: {cpu}% | Uptime: {up_h}h")
    try:
        upd = api.list_files("/plugins/update")["data"]
        staged = [f"{f['attributes']['name']} ({f['attributes']['size']:,} B)" for f in upd]
    except Exception:
        staged = []
    print(f"  Staged in /plugins/update/: {staged or 'none'}")


def cmd_trigger(args):
    target = args[0] if args and not args[0].startswith("--") else "changed"
    deploy = "--no-deploy" not in args
    if target not in ("changed", "all") and target not in ALL_PLUGINS:
        raise SystemExit(f"Unknown target '{target}'. Valid: changed, all, {', '.join(ALL_PLUGINS)}")

    print(f"Triggering GitHub Actions cloud build: target={target}, deploy_to_raznar={deploy}")
    _gh_api(
        "POST",
        f"/actions/workflows/{WORKFLOW_FILE}/dispatches",
        {
            "ref": "main",
            "inputs": {
                "target": target,
                "deploy_to_raznar": deploy,
                "publish_release": True,
                "run_tests": True,
            },
        },
    )
    print("Workflow dispatched! Waiting 5s for run ID...")
    time.sleep(5)
    runs = _gh_api("GET", f"/actions/workflows/{WORKFLOW_FILE}/runs?per_page=1").get("workflow_runs", [])
    if runs:
        r = runs[0]
        print(f"Run #{r['run_number']} started: {r['html_url']}")


def cmd_pull(args):
    target = args[0] if args else "ApexsionsCore"
    plugins = ALL_PLUGINS if target == "all" else [target]
    for p in plugins:
        if p not in ALL_PLUGINS:
            raise SystemExit(f"Unknown plugin '{p}'. Valid: all, {', '.join(ALL_PLUGINS)}")

    api = _raznar_api()
    try:
        api.create_folder("/plugins", "update")
    except Exception:
        pass

    for p in plugins:
        jar_name = f"{p}-1.0.0.jar"
        url = f"https://github.com/{REPO}/releases/download/plugins-latest/{jar_name}"
        print(f"Requesting Raznar Wings direct pull: {url} -> /plugins/update/{jar_name}")
        api._request(
            "POST",
            f"/servers/{api.server_id}/files/pull",
            {
                "url": url,
                "directory": "/plugins/update",
                "filename": jar_name,
                "use_header": False,
                "foreground": True,
            },
        )
        print(f"  OK: {jar_name} pulled directly into Raznar /plugins/update/ (0 bytes via laptop).")


def main():
    if len(sys.argv) < 2 or sys.argv[1] in ("-h", "--help"):
        print(__doc__.strip())
        return
    sub = sys.argv[1].lower()
    if sub == "status":
        cmd_status()
    elif sub == "trigger":
        cmd_trigger(sys.argv[2:])
    elif sub == "pull":
        cmd_pull(sys.argv[2:])
    else:
        raise SystemExit(f"Unknown subcommand '{sub}'. Use: status | trigger | pull")


if __name__ == "__main__":
    main()
