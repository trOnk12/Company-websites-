# Measure a fresh HTTPS connection and a reused one

Use Python 3, OpenSSL and curl with TLS 1.3 support on a Unix-like machine. From the repository root:

```sh
python3 labs/tls-timing/compare.py
python3 labs/tls-timing/compare.py --close
python3 labs/tls-timing/compare.py --delay-ms 100
```

Predict the second request's new-connection count each time. The server listens only on this computer.
The program creates and removes a one-day certificate for localhost. curl trusts that specific
certificate for the lab and still verifies the name. The program sends two requests with one curl
invocation and with one deliberately selected response delay.

The columns measure elapsed time from the start of **each** request. During a fresh request, deduct
`tcp_ready_ms` from `tls_ready_ms` for the TLS setup interval. During reuse, the two timing markers
are zero because neither setup phase took place for that request. The first-byte measurement includes
request travel and server work. Loopback timings differ between runs and do not measure mobile RTT.

In the keep-open and delayed runs expect new-connection counts `1, 0`. In the close run expect
`1, 1`. Reusing an open connection and resuming a TLS session on a new connection are different.
This lab classifies reuse by new connections and makes no claim about session resumption.

[curl write-out reference](https://curl.se/docs/manpage.html#-w)
