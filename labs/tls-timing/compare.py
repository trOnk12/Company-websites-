#!/usr/bin/env python3
"""Time two HTTPS requests to a disposable server on this machine."""

import argparse
from http.server import BaseHTTPRequestHandler, ThreadingHTTPServer
from pathlib import Path
import ssl
import subprocess
from tempfile import TemporaryDirectory
from threading import Thread
from time import sleep


def compare(directory, delay_ms, close_after_reply):
    cert = str(Path(directory) / "localhost.pem")
    key = str(Path(directory) / "localhost-key.pem")
    subprocess.run([
        "openssl", "req", "-x509", "-newkey", "rsa:2048", "-nodes", "-days", "1",
        "-subj", "/CN=localhost", "-addext", "subjectAltName=DNS:localhost",
        "-keyout", key, "-out", cert,
    ], check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

    class Handler(BaseHTTPRequestHandler):
        protocol_version = "HTTP/1.1"

        def do_GET(self):
            sleep(delay_ms / 1000)
            self.send_response(200)
            self.send_header("Content-Length", "2")
            if close_after_reply:
                self.send_header("Connection", "close")
            self.end_headers()
            self.wfile.write(b"OK")

        def log_message(self, *_):
            pass

    context = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    context.minimum_version = ssl.TLSVersion.TLSv1_3
    context.load_cert_chain(cert, key)
    with ThreadingHTTPServer(("127.0.0.1", 0), Handler) as server:
        server.socket = context.wrap_socket(server.socket, server_side=True)
        worker = Thread(target=server.serve_forever)
        worker.start()
        try:
            port = server.server_port
            address = f"https://localhost:{port}/"
            out = subprocess.check_output([
                "curl", "--disable", "--noproxy", "localhost", "--silent", "--show-error",
                "--fail", "--max-time", "8", "--http1.1", "--tlsv1.3", "--cacert", cert,
                "--resolve", f"localhost:{port}:127.0.0.1",
                "--write-out", "%{num_connects},%{time_connect},%{time_appconnect},%{time_starttransfer}\n",
                "--output", "/dev/null", address, "--output", "/dev/null", address,
            ], text=True)
        finally:
            server.shutdown()
            worker.join()
    rows = [line.split(",") for line in out.strip().splitlines()]
    expected_connects = [1, int(close_after_reply)]
    if [int(row[0]) for row in rows] != expected_connects:
        raise RuntimeError(f"Expected new connections {expected_connects}, got {rows}")
    print("request,new_connections,tcp_ready_ms,tls_ready_ms,first_byte_ms")
    for request, (connects, tcp, tls, first) in enumerate(rows, 1):
        tcp, tls, first = (float(value) * 1000 for value in (tcp, tls, first))
        if (int(connects) and not 0 < tcp <= tls <= first) or (not int(connects) and (tcp or tls)):
            raise RuntimeError(f"Unexpected timing boundaries for request {request}")
        if first < delay_ms:
            raise RuntimeError(f"Did not observe the selected server delay for request {request}")
        print(f"{request},{connects},{tcp:.3f},{tls:.3f},{first:.3f}")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--delay-ms", type=int, choices=range(1001), default=30, metavar="0..1000")
    parser.add_argument("--close", action="store_true", help="Ask the server to close after each reply.")
    args = parser.parse_args()
    with TemporaryDirectory() as directory:
        compare(directory, args.delay_ms, args.close)
