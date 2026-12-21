#!/usr/bin/env python3
"""Local TLS 1.3 certificate/leaf-SPKI checks. No system trust changes."""
import argparse
import base64
import hashlib
from pathlib import Path
import socket
import ssl
import subprocess
import tempfile
import threading

HOST = "checkout.test"
REQUEST = b"GET /receipt HTTP/1.1\r\nHost: checkout.test\r\nConnection: close\r\n\r\n"
RESPONSE = b"HTTP/1.1 200 OK\r\nContent-Length: 2\r\nConnection: close\r\n\r\nOK"


def openssl(*args, data=None):
    return subprocess.run(
        ["openssl", *map(str, args)], input=data, capture_output=True,
        check=True, timeout=15,
    ).stdout


def key(path):
    openssl("genpkey", "-algorithm", "EC", "-pkeyopt",
            "ec_paramgen_curve:P-256", "-out", path)


def root(directory, name):
    private = directory / (name + ".key")
    cert = directory / (name + ".pem")
    key(private)
    openssl("req", "-new", "-x509", "-key", private, "-out", cert,
            "-days", "7", "-subj", "/CN=" + name, "-sha256",
            "-addext", "basicConstraints=critical,CA:TRUE,pathlen:0",
            "-addext", "keyUsage=critical,keyCertSign,cRLSign",
            "-addext", "subjectKeyIdentifier=hash")
    return cert, private


def issue(directory, name, private, ca, host, serial):
    csr = directory / (name + ".csr")
    cert = directory / (name + ".pem")
    extension = directory / (name + ".ext")
    extension.write_text(
        "basicConstraints=critical,CA:FALSE\n"
        "keyUsage=critical,digitalSignature\n"
        "extendedKeyUsage=serverAuth\n"
        f"subjectAltName=DNS:{host}\n"
        "subjectKeyIdentifier=hash\nauthorityKeyIdentifier=keyid,issuer\n",
        encoding="ascii",
    )
    openssl("req", "-new", "-key", private, "-out", csr, "-subj", "/CN="+host)
    openssl("x509", "-req", "-in", csr, "-CA", ca[0], "-CAkey", ca[1],
            "-set_serial", serial, "-days", "2", "-extfile", extension,
            "-sha256", "-out", cert)
    return cert, private


def cert_der(cert):
    return openssl("x509", "-in", cert, "-outform", "DER")


def spki_pin(der):
    # SPKI is the encoded public key plus the algorithm identifying its format.
    pem_key = openssl("x509", "-inform", "DER", "-pubkey", "-noout", data=der)
    spki = openssl("pkey", "-pubin", "-outform", "DER", data=pem_key)
    return base64.b64encode(hashlib.sha256(spki).digest()).decode("ascii")


def trial(identity, trust, pins):
    """One fresh TLS connection. Observe what the endpoint actually receives."""
    server = ssl.SSLContext(ssl.PROTOCOL_TLS_SERVER)
    server.minimum_version = ssl.TLSVersion.TLSv1_3
    server.load_cert_chain(*map(str, identity))
    client = ssl.create_default_context(cafile=str(trust))
    client.minimum_version = ssl.TLSVersion.TLSv1_3
    assert client.check_hostname and client.verify_mode == ssl.CERT_REQUIRED
    seen = []
    failures = []
    with socket.socket() as listener:
        listener.bind(("127.0.0.1", 0))
        listener.listen(1)
        listener.settimeout(8)

        def serve():
            try:
                raw, _ = listener.accept()
                with raw:
                    raw.settimeout(8)
                    try:
                        with server.wrap_socket(raw, server_side=True) as channel:
                            data = b""
                            while b"\r\n\r\n" not in data:
                                part = channel.recv(4096)
                                if not part:
                                    break
                                data += part
                                assert len(data) <= 8192
                            if data:
                                seen.append(data)
                                channel.sendall(RESPONSE)
                    except (ssl.SSLError, ConnectionResetError, BrokenPipeError):
                        # A rejected handshake or a client closing before request.
                        pass
            except Exception as error:
                failures.append(error)

        worker = threading.Thread(target=serve)
        worker.start()
        verdict = None
        version = "-"
        try:
            with socket.create_connection(listener.getsockname(), timeout=8) as raw:
                try:
                    with client.wrap_socket(raw, server_hostname=HOST) as channel:
                        version = channel.version()
                        # Extra check, AFTER normal TLS validation, BEFORE HTTP.
                        received_pin = spki_pin(channel.getpeercert(binary_form=True))
                        if pins is not None and received_pin not in pins:
                            verdict = "pin-rejected"
                        else:
                            channel.sendall(REQUEST)
                            response = b""
                            while b"\r\n\r\n" not in response:
                                data = channel.recv(4096)
                                if not data:
                                    break
                                response += data
                            assert response.startswith(b"HTTP/1.1 200 OK\r\n"), response
                            verdict = "accepted"
                except ssl.SSLCertVerificationError as error:
                    # OpenSSL check codes: distinguish name mismatch from untrusted issuer.
                    if error.verify_code == 62:
                        verdict = "name-rejected"
                    elif error.verify_code in (20, 21):
                        verdict = "chain-rejected"
                    else:
                        raise
        finally:
            worker.join(timeout=10)
        assert not worker.is_alive(), "Server did not stop"
        assert not failures, failures
        if verdict == "accepted":
            assert seen == [REQUEST], seen
        else:
            assert not seen, f"Application bytes escaped a rejected connection: {seen!r}"
        return verdict, version, len(seen)


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--single-pin", action="store_true",
                        help="Remove the backup pin in the successful rotation case (must fail)")
    args = parser.parse_args()
    with tempfile.TemporaryDirectory(prefix="course-pinning-") as working:
        directory = Path(working)
        ca_a = root(directory, "Lab Root A")
        ca_b = root(directory, "Lab Root B")
        only_a = ca_a[0]
        both = directory / "both.pem"
        both.write_bytes(ca_a[0].read_bytes() + ca_b[0].read_bytes())
        key_a, key_b, key_x = (directory / (name + ".key") for name in ("A", "B", "X"))
        for private in (key_a, key_b, key_x):
            key(private)
        first = issue(directory, "first", key_a, ca_a, HOST, 101)
        renewed = issue(directory, "renewed", key_a, ca_a, HOST, 102)
        rotated = issue(directory, "rotated", key_b, ca_a, HOST, 103)
        unexpected = issue(directory, "unexpected", key_x, ca_b, HOST, 104)
        wrong_name = issue(directory, "wrong-name", key_a, ca_a, "other.test", 105)
        wrong_chain = issue(directory, "wrong-chain", key_a, ca_b, HOST, 106)
        pin_a, pin_b = (spki_pin(cert_der(identity[0])) for identity in (first, rotated))
        assert pin_a != pin_b
        assert cert_der(first[0]) != cert_der(renewed[0])
        assert spki_pin(cert_der(renewed[0])) == pin_a
        assert spki_pin(cert_der(wrong_name[0])) == pin_a
        assert spki_pin(cert_der(wrong_chain[0])) == pin_a
        print("Renewed certificate bytes differ; SPKI pin A matches")
        a = {pin_a}
        backup = a if args.single_pin else {pin_a, pin_b}
        cases = [
            ("original", first, only_a, a, "accepted"),
            ("renew same key", renewed, only_a, a, "accepted"),
            ("rotate A->B, old client", rotated, only_a, a, "pin-rejected"),
            ("rotate A->B, backup", rotated, only_a, backup, "accepted"),
            ("other trusted issuer, no pins", unexpected, both, None, "accepted"),
            ("other trusted issuer, A/B pins", unexpected, both, backup, "pin-rejected"),
            ("wrong name, correct pin", wrong_name, only_a, a, "name-rejected"),
            ("untrusted issuer, correct pin", wrong_chain, only_a, a, "chain-rejected"),
        ]
        for label, identity, trust, pins, expected in cases:
            result, version, received = trial(identity, trust, pins)
            print(f"{label}: {result}; TLS={version}; requests={received}", flush=True)
            assert result == expected, f"{label}: expected {expected}, got {result}"
            assert received == int(expected == "accepted")
            if expected in ("accepted", "pin-rejected"):
                assert version == "TLSv1.3", version
        print("PASS: certificate validation and the additional leaf pin are distinct")


if __name__ == "__main__":
    main()
