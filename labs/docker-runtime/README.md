# Three Docker failures, one disposable image

Follow [the Docker diagnosis practice chapter](https://pachulski.dev/course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-4). Each case changes a single boundary. The broken result is expected and checked; the repaired result must be exact.

**Docker Engine evidence pending (25 December 2026).** The [first run](https://github.com/trOnk12/Company-websites-/actions/runs/51792494146) and [second run](https://github.com/trOnk12/Company-websites-/actions/runs/51850414315) stopped before any steps ran. Neither produced a Docker trace. The local authoring environment has no Docker daemon. The Docker outcomes below are predictions. A separate local shell check of the worker is described in case 3. The manual-only workflow `Course Docker runtime evidence` can be run when an eligible Linux runner is available.

## Before running: choose the evidence

| Incident | First question | Failure to reproduce | Repair to verify |
| --- | --- | --- | --- |
| Client cannot reach the web server | Which network address is the client actually contacting? | Client tries its own loopback; connection refused | Client on the same bridge uses the server container's name; receives COURSE-READY |
| A welcome page disappears after deployment | Is the running process reading the image directory or a volume mounted on top of it? | Fresh volume with no-copy has no index file | The same image still has its page; a fresh ordinary volume is initialized with that page |
| A worker stops and a receipt exists | Which job ID is in the file? | Stopping job 42 after one second leaves job 41’s receipt in place | An eight-second retry replaces `job-41` with `job-42` on the same volume |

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

Try the [receipt exercise on your phone](https://pachulski.dev/course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-5) before looking at the table. It uses SQLite to check your diagnosis of the first three stops.

The runner starts four workers in turn. Each mounts the same named volume at `/data`. When Docker sends SIGTERM, the worker logs `draining` and waits three seconds. Only then does it write its job ID to `/data/receipt.tmp`, rename that file to `/data/receipt`, log `recorded` and exit zero. The old receipt stays visible until the rename.

For a one-second stop, the runner uses commands like these.

```sh
docker stop --timeout 1 COURSE_WORKER
docker logs COURSE_WORKER
docker inspect --format '{{.State.ExitCode}}' COURSE_WORKER
```

After each stop, a new container mounts the volume read-only and reports the job ID in the receipt or `MISSING` if the file is absent. Runs 1 and 3 both give the worker one second. Predict why those two readers should disagree.

| Run and worker | Job | Timeout | Expected exit | Expected last log | Expected reader result |
| --- | --- | --- | --- | --- | --- |
| 1 · `forced` | `job-41` | 1 s | 137 | `draining` | `MISSING` |
| 2 · `repaired` | `job-41` | 8 s | 0 | `recorded` | `job-41` |
| 3 · `stale` | `job-42` | 1 s | 137 | `draining` | `job-41` |
| 4 · `retry` | `job-42` | 8 s | 0 | `recorded` | `job-42` |

Run 1 starts with an empty volume. Run 3 inherits the receipt from run 2. Docker kills both one-second workers during the wait, so each reader sees what was there before the worker started. A check for any file would incorrectly credit job 42 in run 3. The runner compares the exact ID, exit code and full log. After runs 2 and 4 it also starts another reader to confirm the replacement sees the expected ID.

This checks whether a receipt survives **container replacement**. Power loss, duplicate job processing and the ordering of a real business operation and its acknowledgment need separate tests.

### What the local shell check verified

Try the [receipt exercise](https://pachulski.dev/course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-5) before looking at the [recorded output](worker-output.txt). To repeat the worker check on Linux, put [test_worker.py](test_worker.py) and [verify.py](verify.py) in the same folder and run `python3 -u test_worker.py`. The test uses Python 3, `/bin/sh` and standard Linux utilities. A Python exit result of `-9` means the process received signal 9. Docker reports the status separately in its own run.

On 25 December 2026 the test ran the worker under Debian’s `/bin/sh` with a fresh directory standing in for `/data`. The test sent SIGTERM, enforced the deadlines with SIGKILL and read the shared directory from separate processes. The four reads matched the last column. Two additional reads returned `job-41` after run 2 and `job-42` after run 4.

Two deliberately broken workers failed the checks. Clearing the receipt on startup caused `MISSING` in run 3. Always writing `job-41` caused a wrong ID in run 4 even with exit zero and a `recorded` log. This tests the worker logic and the Python assertions. Docker’s signal delivery, BusyBox, named volumes and container replacement still need a Docker Engine run.

## Which attempt wrote the receipt?

A printer operator asks two questions. “Have we ever recorded job 41?” and “Did the retry just record it?” A single file can give those questions different answers. Try the [phone exercise](https://pachulski.dev/course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-6) first.

Save [attempt.py](attempt.py), [test_worker.py](test_worker.py) and [verify.py](verify.py) in one directory on Linux. Each command starts with an empty temporary directory. The shell writes one value such as `41/1` for job 41, attempt 1. Before you run the commands, predict which value a new reader will see if the second worker has only one second to stop.

1. Run `python3 -u attempt.py --job-only`. The test exits with status 1 on purpose. The reader accepts the file from the first worker because job 41 matches. Look at the second worker’s last log line. Did it finish?
2. Run `python3 -u attempt.py`. Check the job and attempt together. Run 2 changes only the attempt. Run 3 changes only the job compared with the saved pair. Both workers stop early. Only runs 1 and 4 should pass the pair check. The program exits with status 0.
3. Run `python3 -u attempt.py --reuse`. The retry calls itself `41/1` again. The test exits with status 1. Even an exact match now credits the wrong attempt. Give each attempt a fresh identity that survives a restart and repeat step 2.

Compare the [recorded output](attempt-output.txt) with your prediction. The test compares the file with the worker’s independently checked exit status and log. It uses local shell processes running one at a time. A printer could finish printing before the worker records anything. To investigate a duplicate label, you would also need evidence from the printer. Docker Engine behavior remains a separate check.

## Transfer

Suppose run 3 retries job 41. The job number in the file now matches. What evidence would tell you which attempt wrote it? In the phone exercise, change the requested job and check the result. For the welcome page in case 2, predict what rebuilding the image would change if the mounted volume already held an old page. Identify the exact image, volume and file you would inspect.

## Sources

- [Docker bridge networks](https://docs.docker.com/engine/network/drivers/bridge/): custom bridges resolve container names or aliases; the shared network does not require host publication for peer communication.
- [Docker volumes](https://docs.docker.com/engine/storage/volumes/): a fresh empty volume receives existing image contents by default; no-copy prevents it.
- [A volume’s lifecycle](https://docs.docker.com/engine/storage/volumes/#a-volumes-lifecycle) explains why a replacement can read a previous worker’s receipt. For a longer example, see [Docker in Action, second edition, section 4.4.1](https://www.manning.com/preview/docker-in-action-second-edition/chapter-4).
- [Docker stop](https://docs.docker.com/reference/cli/docker/container/stop/): stop sends the configured signal and forcibly kills after the timeout.
- [Docker container list and exit codes](https://docs.docker.com/reference/cli/docker/container/ls/#filter-by-exit-signal): 137 identifies a process killed by signal 9; zero denotes a successful exit.
- [Official BusyBox image metadata](https://hub.docker.com/v2/repositories/library/busybox/tags/1.36.1): observed manifest digest pinned in the runner.
