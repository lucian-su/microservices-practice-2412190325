#!/usr/bin/env python3
"""Week 07 real Docker/API verification. It records evidence; it never fabricates screenshots."""
from pathlib import Path
import contextlib
import json
import os
import subprocess
import sys
import time
import urllib.error
import urllib.request

ROOT = Path(__file__).resolve().parents[2]
os.chdir(ROOT)
DOC = ROOT / "docs/homework/week-07"
EVIDENCE = DOC / "evidence"
STATE = DOC / ".week07-state.json"
BASE = {
    "member": "http://127.0.0.1:8091",
    "activity": "http://127.0.0.1:8092",
    "registration": "http://127.0.0.1:8093",
}

class Tee:
    def __init__(self, *streams):
        self.streams = streams
    def write(self, value):
        for stream in self.streams:
            stream.write(value)
            stream.flush()
        return len(value)
    def flush(self):
        for stream in self.streams:
            stream.flush()

def now():
    return time.strftime("%Y-%m-%d %H:%M:%S %z")

@contextlib.contextmanager
def log(name):
    EVIDENCE.mkdir(parents=True, exist_ok=True)
    path = EVIDENCE / name
    with path.open("w", encoding="utf-8") as handle, contextlib.redirect_stdout(Tee(sys.stdout, handle)):
        print(f"Week07 | 2412190325 施晨煜 | {now()}", flush=True)
        yield

def run(*args):
    print("$ " + " ".join(args), flush=True)
    env = os.environ.copy()
    env["COMPOSE_PARALLEL_LIMIT"] = "1"
    env["BUILDKIT_PROGRESS"] = "plain"
    proc = subprocess.Popen(args, stdout=subprocess.PIPE, stderr=subprocess.STDOUT,
                            text=True, errors="replace", env=env)
    for line in proc.stdout:
        print(line, end="", flush=True)
    if proc.wait():
        raise RuntimeError("Command failed: " + " ".join(args))

def request(service, method, path, body=None, expected=200):
    url = BASE[service] + path
    print(f"\n{method} {url}", flush=True)
    if body is not None:
        print("Request: " + json.dumps(body, ensure_ascii=False), flush=True)
    data = None if body is None else json.dumps(body, ensure_ascii=False).encode()
    req = urllib.request.Request(url, data=data, method=method,
                                 headers={"Content-Type": "application/json"})
    try:
        with urllib.request.urlopen(req, timeout=15) as response:
            code, raw = response.status, response.read().decode()
    except urllib.error.HTTPError as exc:
        code, raw = exc.code, exc.read().decode()
    print(f"HTTP {code}\n{raw}", flush=True)
    if code != expected:
        raise RuntimeError(f"Expected HTTP {expected}, got {code}: {url}")
    if code == 204 or not raw:
        return None
    return json.loads(raw)

def wait_health(url):
    print("Waiting for " + url, flush=True)
    deadline = time.monotonic() + 240
    while time.monotonic() < deadline:
        try:
            with urllib.request.urlopen(url, timeout=5) as response:
                data = json.load(response)
                if response.status == 200 and data.get("status") == "UP":
                    print("Ready: " + url, flush=True)
                    return
        except Exception:
            pass
        time.sleep(2)
    raise RuntimeError("Health check timed out: " + url)

def snapshot(activity_id):
    registrations = request("registration", "GET", "/api/registrations")
    activity = request("activity", "GET", f"/api/activities/{activity_id}")
    current_registrations = [
        item for item in registrations
        if item["activityId"] == activity_id
    ]
    return {
        "registrations": sorted(current_registrations, key=lambda item: item["id"]),
        "reserved": activity["reserved"],
    }

def smoke():
    with log("01-health-and-console.txt"):
        console_port = "18080"
        env_file = ROOT / ".env"
        if env_file.exists():
            for line in env_file.read_text().splitlines():
                if line.startswith("NACOS_CONSOLE_PORT="):
                    console_port = line.split("=", 1)[1].strip()
        console_url = f"http://127.0.0.1:{console_port}/"
        print("GET " + console_url)
        with urllib.request.urlopen(console_url, timeout=10) as response:
            print("HTTP " + str(response.status))
        for service in BASE:
            request(service, "GET", "/actuator/health")
    with log("02-normal-registration-flow.txt"):
        token = str(time.time_ns())
        member = request("member", "POST", "/api/members",
                         {"memberNo": "w07" + token, "name": "Week07服务发现验证"}, 201)
        activity = request("activity", "POST", "/api/activities",
                           {"name": "Week07服务发现验证活动", "location": "活动中心",
                            "startsAt": "2099-11-02T19:00:00", "capacity": 4}, 201)
        registration = request("registration", "POST", "/api/registrations",
                               {"memberId": member["id"], "activityId": activity["id"]}, 201)
        saved = request("registration", "GET", f"/api/registrations/{registration['id']}")
        after = request("activity", "GET", f"/api/activities/{activity['id']}")
        if saved != registration:
            raise RuntimeError("Saved registration differs from creation response")
        if after["reserved"] != 1:
            raise RuntimeError("Activity reservation count did not increase to 1")
        STATE.write_text(json.dumps({"memberId": member["id"], "activityId": activity["id"],
                                     "registrationId": registration["id"]}, ensure_ascii=False))
        print("NORMAL FLOW PASSED: member-service and activity-service were called through discovered instances; registration saved.")
    with log("03-member-service-down.txt"):
        state = json.loads(STATE.read_text())
        before = snapshot(state["activityId"])
        other_member = request("member", "POST", "/api/members",
                               {"memberNo": "w07fail" + token, "name": "故障验证成员"}, 201)
        try:
            run("docker", "compose", "stop", "member-service")
            time.sleep(8)
            request("registration", "POST", "/api/registrations",
                    {"memberId": other_member["id"], "activityId": state["activityId"]}, 503)
            after_failure = snapshot(state["activityId"])
            if after_failure != before:
                raise RuntimeError("Registration data or activity capacity changed while member-service was unavailable")
            print("DEPENDENCY FAILURE PASSED: HTTP 503; local registration and activity capacity unchanged.")
        finally:
            run("docker", "compose", "start", "member-service")
            wait_health(BASE["member"] + "/actuator/health")
            time.sleep(8)
    with log("04-member-service-recovered.txt"):
        recovered = request("registration", "POST", "/api/registrations",
                            {"memberId": other_member["id"], "activityId": state["activityId"]}, 201)
        final_state = snapshot(state["activityId"])
        if len(final_state["registrations"]) != 2 or final_state["reserved"] != 2:
            raise RuntimeError("Recovery call did not create the second registration and reserve the second seat")
        print("RECOVERY PASSED: after member-service re-registered, a new registration returned HTTP 201.")
        print("New registration ID: " + str(recovered["id"]))
    report = (
        f"实际执行时间：{now()}。三项服务健康接口均返回 HTTP 200 / UP；"
        f"正常报名返回 HTTP 201，报名记录和活动 reserved 数量得到核对；"
        f"停止 member-service 后，新报名返回 HTTP 503，报名记录与活动名额未变化；"
        f"恢复并重新注册后，新报名再次返回 HTTP 201，活动 reserved 增至 2。"
        f"详细请求与响应见 docs/homework/week-07/evidence/。"
    )
    index = DOC / "index.md"
    content = index.read_text(encoding="utf-8")
    start, end = "<!-- RESULT-START -->", "<!-- RESULT-END -->"
    if start in content and end in content:
        before, remainder = content.split(start, 1)
        _, after = remainder.split(end, 1)
        index.write_text(before + start + "\n" + report + "\n" + end + after, encoding="utf-8")
    print("\nWEEK07 BUSINESS VERIFICATION PASSED. Results recorded in docs/homework/week-07/index.md.")

def main():
    if len(sys.argv) != 2 or sys.argv[1] != "smoke":
        raise RuntimeError("Usage: python3 scripts/week07/verify.py smoke")
    smoke()

if __name__ == "__main__":
    try:
        main()
    except Exception as exc:
        print("\nWEEK07 VERIFICATION FAILED: " + str(exc), file=sys.stderr)
        sys.exit(1)
