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
