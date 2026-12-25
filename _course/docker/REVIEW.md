# Docker course: review log

## 25 December 2026 · Writable layer and handover to the receipt lab

[Puzzle 11](11-the-containers-own-layer.md) now distinguishes the first copy from subsequent writes to a file in the upper layer. It links directly to the [new receipt exercise](../../course/backend-ops/chapter-diagnose-a-running-docker-container.html#lesson-5). The earlier machine transcript is clearly labelled. The runnable block avoids removing existing containers named box or w2.

Review identified two ambiguous failures in the draft. The new commands check file absence inside the container and fail on a Docker command error. A temporary command stub checked ID-specific cleanup in both /bin/sh and Bash, with normal execution and failures at first creation, second creation, the second container check and the last run. All ten shell paths matched. These tests cover shell control flow only. Repeat the commands with notes:v1 on Docker Engine before treating the edited block as a fresh container measurement.

| Date | Version | Lint | Scores | Found → changed |
| --- | --- | --- | --- | --- |
| 2026-11-22 | Module 1 (puzzles 0–7), first draft | clean | Diagram rubric (author's self-score, /20): process 19, kernel-vm 18, pid-ns 18, mount-ns 18, ns-links 19, user-ns 19, cgroup-limits 18, run-sequence 18. Fresh-learner (pass 2), picture (2b) and expert (2d) reviews: **not yet run**. | Picture check of `.shots/docker/strips/`: the container hid behind the VM box in kernel-vm step 6 → drawn on top, VM label moved above the box; "UID 1000 on host" touched its arrow → boxes widened; "no such process" overlapped a card → moved into the gap. Facts: Android-emulator, Mac `uname`, Kata and userns-remap claims without a fetched quote → removed or replaced by quoted text. Lint: terms that collided with other courses' baselines (process, kernel, image, UID, interface) → linked under "from" or renamed (container image, network interface). |

Smallest SVG text: class d-tiny, 15 px in the 640-wide viewBox, about 11.3 px on the 480 px phone stage.
Real output: every command output on the pages was produced on 22 November 2026 (Docker Engine 29.9.2, containerd
b7a25261, runc 1.5.2, util-linux 2.39.3, Linux 6.18.44, Ubuntu 24.04 host, cgroup v1). cgroup v2 file names and the
Docker Desktop on Mac behaviour are quoted from documentation, not run, and the pages say so.

| Date | Version | Lint | Scores | Found → changed |
| --- | --- | --- | --- | --- |
| 2026-11-22 | Module 1 after the independent strict review (now puzzles 0–8) | clean | Self-scored rubric /20: process 19, kernel-vm 18, pid-ns 18, mount-ns 18, ns-links 19, user-ns 19, memory-limit 18, cpu-quota 18, run-sequence 18. | Exit 137 only when PID 1 is killed (reproduced: child killed → exit 0, OOMKilled true); kernel-vm step 6 now shows the macOS kernel and the VM's version, Docker Desktop on Linux also runs a VM; "root" made a documented homonym (root filesystem vs root user) with a paragraph in 05 and a note in 08; cgroup v2 is the main text, portable commands for v1/v2, dmesg added; Before you start in 00 (Engine install, Multipass, docker group, the permission-denied error, reproduced); 04 table gains time (29.5+) and the cgroup-namespace row; capabilities and DAC_OVERRIDE in 05 with a --cap-drop run; pivot_root vs chroot and propagation in 03; old 06 split into 06 memory and 07 CPU quota (new cpu.stat throttling run), old 07 renumbered to 08; four copyable questions reworked into predictions; roadmap extended to expert and course.json synced. |

| Date | Version | Lint | Scores | Found → changed |
| --- | --- | --- | --- | --- |
| 2026-11-23 | Module 2 (puzzles 9–16), first draft | clean | Self-scored rubric /20: layers 18, overlay 19, writable-layer 18, image-store 18, digest 19, tags 19, pull-sequence 18, index-tree 18. Fresh-learner, picture and expert reviews: not yet run. | All outputs from real runs on the test machine (docker save, docker commit with a real whiteout, overlay mount by hand, a local registry:2 with its request log, imagetools against Docker Hub, an arm64 exec format error). Strip check: a size label on a file chip, a stray dot in image-store, labels touching box edges in tags, crowded labels in pull-sequence, an arrow across a label in index-tree → all moved. Module 1 text touched only where Module 2's words would otherwise be used before taught (03: "thin layer" → "thin writable part", the mount line cut to 20 characters). |
| 2026-11-23 | Module 2 mobile navigation follow-up | clean | Two no-JavaScript phone checks rerun | Lesson 15's literal `WWW-Authenticate` header was one unbroken text token wider than a phone. It expanded the mobile layout viewport, so the visible Next label could not be tapped at its visual position. Rephrased the same captured server, service and scope fields with natural line breaks. |
