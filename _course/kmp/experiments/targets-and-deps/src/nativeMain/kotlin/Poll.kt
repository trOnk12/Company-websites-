import kotlinx.cinterop.ExperimentalForeignApi
import platform.linux.epoll_create1

// A Linux-only API in nativeMain. While linuxX64 is the only native target, nativeMain's targets are all Linux, so this compiles.
@OptIn(ExperimentalForeignApi::class)
fun openPoll(): Int = epoll_create1(0)
