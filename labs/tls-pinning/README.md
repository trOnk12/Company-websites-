# Eight real TLS checks: trust, hostname and leaf public-key pin

[Browser exercise](https://pachulski.dev/labs/tls-pinning/) ·
[Course lesson](https://pachulski.dev/course/security/chapter-keys-and-protected-data-on-a-phone.html#lesson-3)

## Reproduce

Python 3.12 and the OpenSSL command-line tool:

```sh
python3 rotation.py
python3 rotation.py --single-pin
```

The generated test roots, keys and certificates never enter the OS trust
store. Each TLS server listens on an ephemeral port on 127.0.0.1. The
client expects checkout.test without making a DNS request. Each trial
uses a fresh connection with certificate and name validation enabled.
The test records actual received application bytes, not just a connection
flag. A valid chain and a pinned leaf key are independent conditions.

| Trial | Result | HTTP requests |
|---|---|---:|
| Original A | accepted | 1 |
| New certificate, same A | accepted | 1 |
| New key B, only A allowed | pin-rejected | 0 |
| New key B, preinstalled A and B | accepted | 1 |
| X from second trusted root, no pin policy | accepted | 1 |
| Same X, A/B policy | pin-rejected | 0 |
| Wrong DNS name with A | name-rejected | 0 |
| Untrusted root with A | chain-rejected | 0 |

All accepted and pin-rejected cases negotiated TLS 1.3. Rejected name and
chain cases did not enter the post-handshake block. The test verifies
that two certificates with different bytes retain the same SPKI pin for A.
It repeats the comparison for the wrong-name and untrusted-chain cases
to ensure their pins really do match.

21 December 2026: three complete runs on Python 3.12.16 and OpenSSL
3.5.10 passed; the deliberately broken backup policy failed at
`rotate A->B, backup: expected accepted, got pin-rejected`.
That is a controlled rotation rehearsal, not a claim that the lab
implements Android's full network security configuration. In Android the
pin set can match an element of the validated certificate chain. The
exercise intentionally isolates the leaf public key. It neither intercepts
third-party traffic nor weakens system trust.

Official references:
- [Android security with network protocols](https://developer.android.com/privacy-and-security/security-ssl)
- [Android network security configuration](https://developer.android.com/privacy-and-security/security-config)
- [Python ssl, 3.12](https://docs.python.org/3.12/library/ssl.html)
- [RFC 9525: Service Identity in TLS](https://www.rfc-editor.org/rfc/rfc9525.html)

Next field evidence: run the same rotation on the oldest supported Android
build with the actual client trust policy, verify chain pinning and
document a tested emergency replacement. The separate key-recovery and
authorization exercises remain open.
