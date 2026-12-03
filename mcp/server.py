#!/usr/bin/env python3
"""MCP server (stdio, stdlib only) for the free cloud-Android service in this repo.
Tools: android_run(apk_url, package, actions, api_level?) -> run id; android_status(run_id);
android_results(run_id, out_dir) -> downloads screenshots/video/logcat. android_run_and_wait does all three.
Env: GITHUB_TOKEN (fine-grained, this repo only: Actions read/write), optional ANDROID_REPO (default Eslamfoka/android-cloud-test).
Screen is 1440x2560: tap/swipe coordinates are device pixels."""
import urllib.error, json, os, sys, time, urllib.request, zipfile, io, uuid
REPO = os.environ.get("ANDROID_REPO", "Eslamfoka/android-cloud-test")
API = "https://api.github.com/repos/" + REPO
def gh(path, method="GET", body=None, raw=False):
    req = urllib.request.Request(API + path if path.startswith("/") else path, method=method,
        data=json.dumps(body).encode() if body is not None else None,
        headers={"Authorization": "Bearer " + os.environ["GITHUB_TOKEN"], "Accept": "application/vnd.github+json"})
    class NoRedir(urllib.request.HTTPRedirectHandler):
        def redirect_request(self, *a, **k): return None
    try:
        with urllib.request.build_opener(NoRedir).open(req, timeout=120) as r:
            d = r.read()
    except urllib.error.HTTPError as e:
        if e.code in (301, 302, 303, 307) and raw:
            # the download host must not receive our token
            with urllib.request.urlopen(e.headers["Location"], timeout=120) as r2:
                d = r2.read()
        else:
            raise
    return d if raw else (json.loads(d) if d else {})
def dispatch(a):
    rid = "r" + uuid.uuid4().hex[:8]
    gh("/actions/workflows/android-service.yml/dispatches", "POST", {"ref": "main", "inputs": {
        "apk_url": a["apk_url"], "package": a["package"], "request_id": rid,
        "actions": a.get("actions", "launch; wait 12; shot home"), "api_level": str(a.get("api_level", "30"))}})
    return rid
def status(run_id):
    r = gh(f"/actions/runs/{run_id}")
    return {"run_id": run_id, "status": r["status"], "conclusion": r["conclusion"], "url": r["html_url"]}
def results(run_id, out_dir):
    arts = gh(f"/actions/runs/{run_id}/artifacts")["artifacts"]
    if not arts: return {"error": "no artifact yet"}
    z = gh(f"/actions/artifacts/{arts[0]['id']}/zip", raw=True)
    os.makedirs(out_dir, exist_ok=True)
    zipfile.ZipFile(io.BytesIO(z)).extractall(out_dir)
    return {"dir": out_dir, "files": sorted(os.listdir(out_dir))}
def run_and_wait(a):
    before = {r["id"] for r in gh("/actions/workflows/android-service.yml/runs?per_page=5")["workflow_runs"]}
    dispatch(a)
    rid = None
    for _ in range(40):
        time.sleep(3)
        new = [r for r in gh("/actions/workflows/android-service.yml/runs?per_page=5")["workflow_runs"] if r["id"] not in before]
        if new: rid = new[0]["id"]; break
    if rid is None: return {"error": "run did not start"}
    for _ in range(120):
        s = status(rid)
        if s["status"] == "completed": break
        time.sleep(10)
    s["results"] = results(rid, a.get("out_dir", f"/tmp/android-{rid}"))
    return s
TOOLS = {
 "android_run": ("Start a run on a free cloud Android emulator. actions = ';'-separated: launch, wait N, shot NAME, tap X Y, swipe X1 Y1 X2 Y2, text WORDS, key NAME, back, home, record SECS NAME, ui NAME, shell CMD. Screen 1440x2560.",
   {"apk_url": "string", "package": "string", "actions": "string", "api_level": "string"}, ["apk_url", "package"], lambda a: status(find_after(a))),
 "android_status": ("Status of a run.", {"run_id": "integer"}, ["run_id"], lambda a: status(a["run_id"])),
 "android_results": ("Download a finished run's screenshots, recordings, UI dumps, logcat, steps.log into out_dir.", {"run_id": "integer", "out_dir": "string"}, ["run_id", "out_dir"], lambda a: results(a["run_id"], a["out_dir"])),
 "android_run_and_wait": ("Run, wait (about 4 min) and download results in one call. Optional out_dir.", {"apk_url": "string", "package": "string", "actions": "string", "api_level": "string", "out_dir": "string"}, ["apk_url", "package"], run_and_wait),
}
def find_after(a):
    before = {r["id"] for r in gh("/actions/workflows/android-service.yml/runs?per_page=5")["workflow_runs"]}
    dispatch(a)
    for _ in range(40):
        time.sleep(3)
        new = [r for r in gh("/actions/workflows/android-service.yml/runs?per_page=5")["workflow_runs"] if r["id"] not in before]
        if new: return new[0]["id"]
    raise RuntimeError("run did not start")
def send(o): sys.stdout.write(json.dumps(o) + "\n"); sys.stdout.flush()
for line in sys.stdin:
    if not line.strip(): continue
    m = json.loads(line); i = m.get("id"); meth = m.get("method")
    if meth == "initialize":
        send({"jsonrpc": "2.0", "id": i, "result": {"protocolVersion": "2024-11-05", "capabilities": {"tools": {}}, "serverInfo": {"name": "android-cloud", "version": "0.1"}}})
    elif meth == "tools/list":
        send({"jsonrpc": "2.0", "id": i, "result": {"tools": [{"name": n, "description": d, "inputSchema": {"type": "object", "properties": {k: {"type": t} for k, t in p.items()}, "required": req}} for n, (d, p, req, _) in TOOLS.items()]}})
    elif meth == "tools/call":
        n = m["params"]["name"]
        try: out = {"content": [{"type": "text", "text": json.dumps(TOOLS[n][3](m["params"].get("arguments", {})))}]}
        except Exception as e: out = {"isError": True, "content": [{"type": "text", "text": f"{type(e).__name__}: {e}"}]}
        send({"jsonrpc": "2.0", "id": i, "result": out})
    elif i is not None:
        send({"jsonrpc": "2.0", "id": i, "result": {}})
