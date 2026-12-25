#!/usr/bin/env python3
"""Verify bridge DNS, volume initialization and worker shutdown on Docker Engine."""

import json
import shutil
from pathlib import Path
import subprocess
import tempfile
import time
import uuid

# Multi-platform manifest digest for the official busybox:1.36.1 image.
BASE = "busybox@sha256:73aaf090f3d85aa34ee199857f03fa3a95c8ede2ffd4cc2cdb5b94e566b11662"
PREFIX = "course-docker-" + uuid.uuid4().hex[:12]
TAG = PREFIX + ":fixture"
LABEL = "dev.pachulski.course.lab=" + PREFIX
BODY = "COURSE-READY"


def require(condition, reason):
    if not condition:
        raise RuntimeError(reason)


def docker(*args, expected=0, timeout=30):
    cmd = ["docker", *args]
    p = subprocess.run(cmd, text=True, capture_output=True, timeout=timeout)
    if p.returncode != expected:
        raise RuntimeError(f"{cmd!r}: rc={p.returncode}, expected {expected}\n{p.stdout}\n{p.stderr}")
    return p.stdout.strip(), p.stderr.strip()


class Lab:
    def __init__(self):
        self.containers = []
        self.networks = []
        self.volumes = []
        self.built = False

    def name(self, suffix):
        return PREFIX + "-" + suffix

    def network(self):
        name = self.name("net")
        docker("network", "create", "--driver", "bridge", "--internal", "--label", LABEL, name)
        self.networks.append(name)
        return name

    def volume(self, suffix):
        name = self.name(suffix)
        docker("volume", "create", "--label", LABEL, name)
        self.volumes.append(name)
        return name

    def build(self):
        docker("pull", BASE, timeout=150)
        base_id, _ = docker("image", "inspect", "--format", "{{.Id}}", BASE)
        print(f"Base manifest={BASE}; local base image ID={base_id}")
        with tempfile.TemporaryDirectory() as path:
            Path(path, "Dockerfile").write_text(
                f"FROM {BASE}\n"
                "RUN mkdir -p /srv/course && printf 'COURSE-READY\\n' > /srv/course/index.html\n",
                encoding="utf-8",
            )
            # No network access is needed for the build command inside the image.
            docker("build", "--network=none", "--label", LABEL, "--tag", TAG, path, timeout=120)
            self.built = True
        self.image, _ = docker("image", "inspect", "--format", "{{.Id}}", TAG)
        print(f"Fixture image ID={self.image}; all cases use this image ID")

    def run(self, suffix, *command, options=(), expected=0, detached=False):
        name = self.name(suffix)
        self.containers.append(name)
        mode = ["-d"] if detached else ["--rm"]
        opts = ["--network", "none"] if "--network" not in options else []
        out, err = docker("run", *mode, "--name", name, "--label", LABEL,
                          *opts, *options, self.image, *command, expected=expected)
        return (name if detached else out), err

    def cleanup(self):
        errors = []
        for kind, names in (("container", self.containers),
                            ("network", self.networks), ("volume", self.volumes)):
            for name in reversed(names):
                try:
                    fmt = "{{json .Config.Labels}}" if kind == "container" else "{{json .Labels}}"
                    result = subprocess.run(["docker", kind, "inspect", "--format", fmt, name],
                                            capture_output=True, text=True, timeout=15)
                    if result.returncode:
                        # Docker has a distinct 'No such' response for absent objects.
                        if "No such" in result.stderr:
                            continue
                        raise RuntimeError(result.stderr.strip())
                    labels = json.loads(result.stdout) or {}
                    require(labels.get("dev.pachulski.course.lab") == PREFIX,
                            f"refusing cleanup of unowned {kind} {name}")
                    extra = ["--force"] if kind == "container" else []
                    docker(kind, "rm", *extra, name)
                except Exception as error:
                    errors.append(str(error))
        if self.built:
            try:
                # Remove only the uniquely named fixture tag, never the base image.
                docker("image", "rm", TAG)
            except Exception as error:
                errors.append(str(error))
        require(not errors, "cleanup failed: " + "; ".join(errors))


def ready(read, expected):
    end = time.monotonic() + 10
    last = ""
    while time.monotonic() < end:
        try:
            last = read()
            if last == expected:
                return
        except RuntimeError as error:
            last = str(error)
        time.sleep(0.15)
    raise RuntimeError(f"fixture did not become ready: {last}")


def network_case(lab):
    print("\nBRIDGE")
    net = lab.network()
    server, _ = lab.run("web", "httpd", "-f", "-p", "8080", "-h", "/srv/course",
                        options=("--network", net), detached=True)
    ready(lambda: docker("exec", server, "wget", "-T", "2", "-qO-", "http://127.0.0.1:8080")[0], BODY)
    published, _ = docker("port", server)
    require(not published, "unexpected host port mapping")
    web_net, _ = docker("network", "inspect", "--format", "{{json .Containers}}", net)
    require(any(x["Name"] == server for x in json.loads(web_net).values()),
            "server not found on exercise network")
    print(f"server={server}; bridge={net}; host ports=none")
    # Start the client on the same bridge each time, changing only the destination.
    _, wrong = lab.run("loopback", "wget", "-T", "2", "-O-", "http://127.0.0.1:8080",
                       options=("--network", net), expected=1)
    require("Connection refused" in wrong or "connection refused" in wrong,
            "loopback failed for an unexpected reason: " + wrong)
    print(f"client loopback: refused; {wrong.splitlines()[-1]}")
    good, _ = lab.run("peer", "wget", "-T", "2", "-qO-", f"http://{server}:8080",
                      options=("--network", net))
    require(good == BODY, "peer name did not return the exact page")
    print(f"client peer name: {good}")


def mount_case(lab):
    print("\nMOUNTS")
    path = "/srv/course/index.html"
    raw, _ = lab.run("raw-before", "cat", path)
    require(raw == BODY, "image fixture missing")
    empty = lab.volume("empty")
    seed = lab.volume("seed")
    no_copy, _ = lab.run("hide", "sh", "-c", "test ! -e /srv/course/index.html && echo MISSING",
                         options=("--mount", f"type=volume,src={empty},dst=/srv/course,volume-nocopy"))
    require(no_copy == "MISSING", "no-copy mount did not hide the image file")
    raw_after, _ = lab.run("raw-after", "cat", path)
    require(raw_after == BODY, "the image file changed after mounting the volume")
    copied, _ = lab.run("seeded", "cat", path,
                       options=("--mount", f"type=volume,src={seed},dst=/srv/course"))
    require(copied == BODY, "default volume initialization did not copy the image file")
    for volume in (empty, seed):
        driver, _ = docker("volume", "inspect", "--format", "{{.Driver}}", volume)
        print(f"volume={volume}, driver={driver}")
    print(f"image={raw}; fresh no-copy volume={no_copy}; image after mount={raw_after}; seeded={copied}")


WORKER = r"""
set -eu
job=$1
trap '
    echo draining
    sleep 3
    printf "%s\n" "$job" > /data/receipt.tmp
    mv /data/receipt.tmp /data/receipt
    echo recorded
    exit 0
' TERM
echo ready
while :; do sleep 0.1; done
"""


def worker_case(lab, suffix, volume, job, seconds, *, expected_exit, expected_receipt):
    # sh -c sets $0 to "worker" and $1 to the requested job ID.
    worker, _ = lab.run(suffix, "sh", "-c", WORKER, "worker", job,
                        options=("--mount", f"type=volume,src={volume},dst=/data",
                                 "--stop-signal", "SIGTERM"), detached=True)
    ready(lambda: docker("logs", worker)[0], "ready")
    docker("stop", "--timeout", str(seconds), worker, timeout=20)
    lines = docker("logs", worker)[0].splitlines()
    state, _ = docker("inspect", "--format", "{{.State.ExitCode}}", worker)
    receipt, _ = lab.run(suffix + "-reader", "sh", "-c",
                         "if test -f /data/receipt; then cat /data/receipt; else echo MISSING; fi",
                         options=("--mount", f"type=volume,src={volume},dst=/data,readonly"))
    print(f"worker={suffix}; job={job}; stop timeout={seconds}; exit={state}; logs={lines}; receipt={receipt}")
    # A killed worker can leave an earlier job's file in place. Check each observation independently.
    expected_lines = ["ready", "draining"] + (["recorded"] if expected_exit == 0 else [])
    require(lines == expected_lines, f"{suffix}: unexpected stop log {lines}")
    require(state == str(expected_exit), f"{suffix}: expected exit {expected_exit}, got {state}")
    require(receipt == expected_receipt,
            f"{suffix}: expected receipt {expected_receipt}, got {receipt} after stopping {job}")


def check_replacement(lab, suffix, volume, job):
    stored, _ = lab.run(suffix, "cat", "/data/receipt",
                        options=("--mount", f"type=volume,src={volume},dst=/data,readonly"))
    require(stored == job, f"{suffix}: replacement expected {job}, got {stored}")
    print(f"new container sees {stored} on the same volume")


def shutdown_case(lab):
    print("\nSTOP AND REPLACEMENT")
    volume = lab.volume("jobs")
    worker_case(lab, "forced", volume, "job-41", 1, expected_exit=137, expected_receipt="MISSING")
    # Same volume and job, different worker and stop timeout.
    worker_case(lab, "repaired", volume, "job-41", 8, expected_exit=0, expected_receipt="job-41")
    check_replacement(lab, "final-check", volume, "job-41")

    # Leave job-41's receipt in place for the next job.
    worker_case(lab, "stale", volume, "job-42", 1, expected_exit=137, expected_receipt="job-41")
    worker_case(lab, "retry", volume, "job-42", 8, expected_exit=0, expected_receipt="job-42")
    check_replacement(lab, "retry-check", volume, "job-42")


def main():
    require(shutil.which("docker") is not None, "Docker CLI not found; run on a disposable Linux Docker Engine")
    # Keep this deliberately local: a learner must not run destructive fault tests on a remote engine.
    context, _ = docker("context", "show")
    endpoint, _ = docker("context", "inspect", "--format", "{{.Endpoints.docker.Host}}", context)
    require(endpoint.startswith("unix://"), "use a local Unix-socket Docker context")
    # DOCKER_HOST and DOCKER_CONTEXT can override the selected context; check the effective override.
    import os
    require(not os.environ.get("DOCKER_HOST") or os.environ["DOCKER_HOST"].startswith("unix://"),
            "remote DOCKER_HOST is not supported")
    version, _ = docker("version", "--format", "{{.Server.Version}}")
    image_os, _ = docker("info", "--format", "{{.OSType}}/{{.Architecture}}")
    require(image_os.startswith("linux/"), "use Linux containers")
    print(f"Docker Engine {version}; {image_os}; lab={PREFIX}")
    lab = Lab()
    try:
        lab.build()
        network_case(lab)
        mount_case(lab)
        shutdown_case(lab)
    finally:
        lab.cleanup()
    print("\nPASS: bridge destination, volume masking/copy-up, forced stop and replacement receipt")


if __name__ == "__main__":
    main()
