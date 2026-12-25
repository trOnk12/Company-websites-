# A deleted log still occupies storage

This Linux experiment creates a four-MiB file, opens it, removes its pathname and inspects the descriptor that still refers to it. It then closes the descriptor and verifies that the corresponding procfs entry disappears.

Before running it, predict these observations:

1. Does the pathname still exist after `unlink`?
2. What does `/proc/<pid>/fd/<number>` point to?
3. What size and link count does `fstat` report?
4. Which observation changes only after `close`?

Run it with Python 3 on Linux:

```sh
python3 open_deleted.py
```

The script uses a private temporary directory, removes it on exit and contains assertions for every claimed boundary. It needs Linux procfs mounted at `/proc`.

In a real incident, identify the process and descriptor before acting. Preserve data that still matters, then close the owning descriptor through the application's supported reopen or shutdown path. Test log rotation so the application closes the old file before treating deletion as recovery.

Sources:

- [Linux kernel procfs documentation](https://docs.kernel.org/filesystems/proc.html#proc-pid-fd-list-of-symlinks-to-open-files)
- [Linux `unlink(2)` manual](https://man7.org/linux/man-pages/man2/unlink.2.html)

## The port is still in use after one close

Run `python3 socket_owner.py` on Linux with Python 3.9 or newer and procfs mounted. The script asks the kernel to pick a free port on `127.0.0.1`. It duplicates the listener's file descriptor, giving the process two handles for the same socket. A separate socket attempts to bind to the same address and port. Predict what happens before either handle closes, after the first close and after the last close.

| Observation | Both handles open | First handle closed | Both closed |
| --- | --- | --- | --- |
| Descriptor links to the old socket | Two | One | Zero |
| Old listener in the TCP table | Present | Present | Absent |
| Can the replacement bind? | `EADDRINUSE` | `EADDRINUSE` | Yes |

Read `socket:[number]` from the process's descriptor link. Match the number to the inode column in `/proc/self/net/tcp`, and check state `0A` (listening) and the local address. The kernel's table covers the network namespace. The descriptor links establish which handles in this process refer to the socket. The table format is an inspection tool for this exercise. In a real incident, start with the local listener list, the service's network namespace and its approved shutdown procedure.

The repair closes the last handle, then the replacement binds, accepts a connection and receives one byte. As a transfer check, predict what would happen if the duplicate closed first. Record which link you expect to disappear and when a replacement can bind. Then run `python3 socket_owner.py --duplicate-first` to check. Both runs use fresh sockets, one process, one IPv4 loopback endpoint and no connection to the old listener. A service that inherited descriptors across processes or handled real connections needs separate evidence.

On Linux 6.18.64 with Python 3.12.16 on 11 December 2026, both close orders passed 11 runs each. In the first default run, descriptors 3 and 4 pointed to `socket:[1574]`. Closing 3 still gave `EADDRINUSE`. Closing 4 removed the old row and the replacement on the same port read one byte with inode 1579. In the changed-order run, 4 closed first and 3 kept the listener alive. Port and inode numbers are assigned at run time.

Sources and further reading

- [Linux `proc_pid_fd(5)`](https://man7.org/linux/man-pages/man5/proc_pid_fd.5.html) documents the `socket:[inode]` link format.
- [Linux `dup(2)`](https://man7.org/linux/man-pages/man2/dup.2.html) states that the descriptions are shared, “the same open file description”.
- [Linux `bind(2)`](https://man7.org/linux/man-pages/man2/bind.2.html) describes `EADDRINUSE`: “The given address is already in use.”
- [Kernel documentation for the TCP table](https://docs.kernel.org/networking/proc_net_tcp.html) documents the fields and notes that the interface is deprecated in favor of `tcp_diag`.
- Michael Kerrisk, [The Linux Programming Interface](https://man7.org/tlpi/), for file-descriptor lifetime and socket fundamentals.

## The helper still owns the listener

Follow the [prediction in the Linux resource chapter](https://pachulski.dev/course/android/chapter-read-linux-resource-evidence.html#lesson-7).
The parent starts a separate Python process and waits for it to print `ready`.
In the first run it passes the listening descriptor. In the second it passes none.
The parent closes its descriptor in both runs.

```sh
python3 socket_owner.py --with-helper
python3 socket_owner.py --without-passing
```

| What the exercise checks | Pass the descriptor | Skip passing the descriptor |
| --- | --- | --- |
| Helper's descriptor for the original inode | Present | Absent |
| Attempt a new bind after the parent closes | `EADDRINUSE` | Succeeds while the helper is alive |
| Receive one byte on the replacement | After helper exit | Before helper exit |

Each variant passed five runs on 19 December 2026 on Linux 6.18.64
with Python 3.12.16. Each run checks the two processes' network namespace,
prints the endpoint and parent and helper process IDs, and verifies the old
listening socket is gone before a replacement takes over. The two
single-process close orders also passed. All listeners bind to IPv4 loopback.
The experiment uses a shared namespace and leaves the original listener
without accepted connections. A service-manager or container deployment with
its own stop policy remains a separate check.

- [Python 3.12 subprocess](https://docs.python.org/3.12/library/subprocess.html#subprocess.Popen) documents `pass_fds`, a sequence of descriptors to “keep open between the parent and child”.
- [Linux descriptor links](https://man7.org/linux/man-pages/man5/proc_pid_fd.5.html) shows how a socket's inode appears under each process's `fd` directory.
- Michael Kerrisk, [*The Linux Programming Interface*](https://man7.org/tlpi/), covers descriptor lifetime and child process startup.

## One socket under two descriptor numbers

[Predict the report on your phone](https://pachulski.dev/course/android/chapter-read-linux-resource-evidence.html#lesson-9).
The [activation trace](activation-output.txt) shows two different sockets under descriptor 3 in different processes. Now turn the question around. Can two different descriptor numbers keep the same socket alive?

```sh
python3 socket_owner.py --move-in-helper
python3 socket_owner.py --without-passing
```

With the first flag, the helper duplicates the inherited listener onto descriptor 8 and closes its original before the parent inspects it. If the original is already 8, the script chooses 9. On the [recorded run](moved-output.txt), parent 39 held descriptor 3 for socket 140344 and helper 40 held descriptor 8 for that socket. The parent closed 3. A replacement could only bind once the helper exited. It then read a byte. Without passing the listener, the replacement read the byte while the helper was still alive.

Linux [dup2](https://man7.org/linux/man-pages/man2/dup.2.html) gives the caller another descriptor referring to the same open file description. [accept](https://man7.org/linux/man-pages/man2/accept.2.html) gives it a new socket for a connection. Trace each link while the descriptor is live. Process IDs, ports and inode numbers can change across runs.

## Who accepts calls when the worker is gone?

[Predict first in the practice chapter](https://pachulski.dev/course/android/chapter-read-linux-resource-evidence.html#lesson-8).
On Linux with Python 3.9+, readable /proc entries for your own processes and
`systemd-socket-activate` on PATH, run `python3 activation.py`. No unit files,
privileges or preselected ports are needed. The script starts and stops its
own local launcher. It binds a fresh IPv4 loopback listener for each run,
hands it over as descriptor 3 and closes the test process's copy.

The worker reports its process ID, the socket number behind descriptor 3,
whether that socket is listening and the network namespace. The client
closes first. Compare the number to the original listener **in that run**.
The numbers are assigned at runtime.

| Observation | Default | With `--accept` |
| --- | --- | --- |
| First worker PID compared with launcher | Same | Different |
| Worker descriptor 3 | Original listener | Connection for one client |
| Worker reports listening | 1 | 0 |
| Bind immediately after worker exit | Succeeds | EADDRINUSE |
| Proof of service | Replacement reads a byte | Another worker replies before the launcher stops. Replacement then reads a byte. |

On 21 December 2026 both paths passed five consecutive runs with Linux
6.18.64, systemd 257.13 and Python 3.12.16. In the first default run process
9 used listener 58110. With `--accept`, launcher 10 kept listener 58120,
worker 11 reported socket 56133 and worker 12 answered the second request.
The probe verified that launcher 10 retained a descriptor for 58120 after
worker 11 exited. A failed bind alone would not have identified the owner.

This checks the activation utility on one host. It does not start a system
service, demonstrate a deployed unit's stop policy or cross a container
network boundary. Keep the listener identity separate from a reused
descriptor number when investigating a real service.

- [systemd-socket-activate(1)](https://man7.org/linux/man-pages/man1/systemd-socket-activate.1.html) says the launcher can “pass the connection socket”.
- [sd_listen_fds(3)](https://man7.org/linux/man-pages/man3/sd_listen_fds.3.html) describes the inherited descriptors beginning at 3.
- [proc_pid_fd(5)](https://man7.org/linux/man-pages/man5/proc_pid_fd.5.html) shows the format of socket links.
- Michael Kerrisk, *The Linux Programming Interface*, chapters 56 and 60, for listening sockets and server design.
