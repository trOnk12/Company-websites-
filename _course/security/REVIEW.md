# Review log: Encryption, from the ground up

Every course-clarity run adds a row. Pass bar: lint clean, every puzzle and diagram at least 8.

| Date | Version | Lint | Scores | What the review found → what changed |
|---|---|---|---|---|
| 2026-12-19 | Accounts practice | clean | learner 5 → 8; technical 8 | Taught the two event names before asking for a prediction; introduced service-generated IDs in plain English; added independent 401 and 503 checks, a missing-field failure and a second service ID. Clarified native public client PKCE and browser authorization. See the [catalog review](../LESSON-REVIEW.md). |
| 2026-11-16 | v1: module 1 (6 puzzles) | clean | text: 8 · 7 · 7 · 8 · 5 · 5 — pictures: 6 · 6 · 6 · 8 · 4 · 5 | Correctness: P5 had TLS 1.3's order wrong (the certificate and signature travel encrypted, after the key exchange: RFC 8446 "Everything after this phase is encrypted"); the per-record check is keyed (AEAD), not a plain hash; P4's "lock the digest with the private key" fits RSA only and suggested signing is encrypting; P1 implied AES scrambles each block alone. Clarity: key pairs never introduced as a new kind of key; nothing said authorities check who owns a name, or that certificates are public. → All rewritten from the RFC; key pair term added; TLS diagram redrawn in the real order. Re-review running. |
| 2026-11-16 | v2 re-review | clean | text: 9 · 7 · 8 · 8 · 7 · 6 — pictures: 7 · 6 · 5 · 8 · 5 · 7 | Correctness again: AES doesn't add the check, the AEAD mode does; counter mode scrambles a counter mixed into the data; keys are derived from the shared secret; the Finished messages were missing. → Keyed check introduced in P3 and reused in P5; P5 names authenticated encryption, the tag and Finished; P1's counter aside rewritten. Across all courses: 64 of 123 questions had a guessable pattern (only the right answer two-part "X; Y", or every wrong one starting "Because"): rewritten, and the lint now rejects both. |

## 21 December 2026 · What a pin actually checks

The rotation lesson now separates trust, service name and the additional
public-key restriction. It defines SPKI before asking why a renewed
certificate still works. The local test generates certificates with the
same and different keys, verifies eight real TLS 1.3 connections, counts
HTTP requests at the server and fails when the rotation backup is removed.
The browser prediction uses the same eight conditions. [Run and limits](../../labs/tls-pinning/README.md).
The explanation distinguishes leaf pinning in the fixture from Android
chain matching and does not recommend routine pinning. Existing lesson
title and identifier stay unchanged. Real device and deployment evidence
remains open; no independent learner score is claimed.
