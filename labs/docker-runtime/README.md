# Three Docker failures, one disposable image

Follow [the Docker diagnosis practice chapter](https://pachulski.dev/course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-4). Each case changes a single boundary. The broken result is expected and checked; the repaired result must be exact.

**Runtime evidence pending (25 December 2026).** The script is syntax-checked and independently reviewed. A [dedicated GitHub Actions run](https://github.com/trOnk12/Company-websites-/actions/runs/51792494146) failed before a runner started, with no executed steps and no artifact. The local authoring environment has no Docker daemon. The expected outcomes below are not claimed as observed Docker results. The manual-only workflow `Course Docker runtime evidence` can be run after an eligible Linux runner is available.

## Before running: choose the evidence

| Incident | First question | Failure to reproduce | Repair to verify |
| --- | --- | --- | --- |
| Client cannot reach the web server | Which network address is the client actually contacting? | Client tries its own loopback; connection refused | Client on the same bridge uses the server container's name; receives COURSE-READY |
| A welcome page disappears after deployment | Is the running process reading the image directory or a volume mounted on top of it? | Fresh volume with no-copy has no index file | The same image still has its page; a fresh ordinary volume is initialized with that page |
| Worker announces draining but a result is absent | Did the process complete its cleanup before it was killed? | One-second stop budget cannot cover the three-second cleanup | A replacement on the same volume receives eight seconds and records job-41 |

Do not rebuild an unrelated image layer to fix any of these failures. Predict the output for each case first.

## Run it

Use a disposable local Linux Docker Engine, Python 3 and a network connection to download the official base image. Docker Desktop running Linux containers through a local Unix socket is acceptable. Do not run failure drills against a live deployment or an unfamiliar remote Docker context.

Download [verify.py](verify.py) and run:

```sh
python3 -u verify.py
```

The program pulls the official BusyBox 1.36.1 image by its immutable multi-platform manifest digest. It builds a tiny fixture containing the page `COURSE-READY` at `/srv/course/index.html`. The output records the Docker Engine version, architecture, digest and local image IDs. Every run in the lab uses the same built image ID, not a mutable tag.

The runner uses a uniquely named internal bridge, containers, and named volumes. It publishes no host ports, uses no host directory mount, uses no privileged container, and does not prune anything. It deletes only the named, labelled resources created by the exercise and the unique temporary image tag. The official base image can remain in your local image cache. An interrupted or failed Docker daemon can prevent cleanup; investigate only the printed course-specific prefix rather than using a general prune command.

## Case 1 · A port is not a global address

The server listens on port 8080 in its own network context. The first client attempts `127.0.0.1:8080`: that address refers to the client's own container, where no program listens. The second client uses the server's name on the exercise's user-defined bridge. Docker resolves that name to the server's address, and the request reaches the actual listener.

The equivalent commands (runner substitutes unique names):

```sh
docker port COURSE_WEB
docker network inspect COURSE_NET
docker run --rm --network COURSE_NET COURSE_IMAGE wget -T 2 -O- http://127.0.0.1:8080
docker run --rm --network COURSE_NET COURSE_IMAGE wget -T 2 -qO- http://COURSE_WEB:8080
```

The exercise checks that no host ports were published, the server belongs to the bridge, the loopback request fails with a connection-refused error, and the peer-name request returns the exact page. Publishing a host port is not the repair for a client using its own loopback.

## Case 2 · The image file is still there

A mount makes another directory appear at the destination path. Docker can initialize a fresh empty volume by copying files from the underlying image. Here the no-copy option deliberately prevents that initialization.

```sh
docker run --rm --network none COURSE_IMAGE cat /srv/course/index.html
docker run --rm --network none --mount type=volume,src=EMPTY,dst=/srv/course,volume-nocopy COURSE_IMAGE ls -A /srv/course
docker run --rm --network none --mount type=volume,src=SEEDED,dst=/srv/course COURSE_IMAGE cat /srv/course/index.html
```

Both volumes must be fresh. No-copy leaves the index absent, while the ordinary mount copies the file. The runner also verifies the original page directly from the image *after* the empty mount has hidden it. The mount did not delete it from the image.

## Case 3 · Stopping and recording are different events

The worker installs a handler for SIGTERM, the signal Docker sends first in this experiment. It logs `draining`, waits three seconds, writes the job's receipt into a named volume, renames the temporary file, logs `recorded` and exits zero. The receipt is written only after the wait.

```sh
docker stop --timeout 1 COURSE_WORKER
docker logs COURSE_WORKER
docker inspect --format '{{.State.ExitCode}}' COURSE_WORKER
```

At the one-second timeout, Docker forcibly stops the process. The expected log contains `ready` and `draining`, but no `recorded`; the exit code is 137 and the file is absent. A replacement container uses the same volume but an eight-second stop budget. It records job-41, exits zero, and another container reads the same receipt. An exit code or log line alone does not establish a durable outcome.

This is an observable marker that survives **container replacement**, not a guarantee of persistence through power loss or a complete exactly-once processing protocol. Production systems also need correct job identity, durable effect/acknowledgment ordering and a recovery policy.

## Transfer

A deployment uses an existing volume and an earlier job already has a receipt. Predict why rebuilding the image might not update the mounted directory, and why checking only whether *any* receipt exists might falsely say that a new job succeeded. Describe two changed inputs and which contents you would inspect. Always identify the exact image and receipt for the job under test.

## Sources

- [Docker bridge networks](https://docs.docker.com/engine/network/drivers/bridge/): custom bridges resolve container names or aliases; the shared network does not require host publication for peer communication.
- [Docker volumes](https://docs.docker.com/engine/storage/volumes/): a fresh empty volume receives existing image contents by default; no-copy prevents it.
- [Docker stop](https://docs.docker.com/reference/cli/docker/container/stop/): stop sends the configured signal and forcibly kills after the timeout.
- [Docker container list and exit codes](https://docs.docker.com/reference/cli/docker/container/ls/#filter-by-exit-signal): 137 identifies a process killed by signal 9; zero denotes a successful exit.
- [Official BusyBox image metadata](https://hub.docker.com/v2/repositories/library/busybox/tags/1.36.1): observed manifest digest pinned in the runner.
