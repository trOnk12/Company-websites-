# Transport: from bytes on a wire to a defensible diagnosis

The learner starts with a request that does not make progress and ends with a repeatable diagnosis tied to a trace, a protocol boundary and a changed case. This is a transport roadmap, not a glossary: every stage names what to predict, what to observe and what would falsify the explanation. The [module list](course.json) is the published main path; the standalone [QUIC flow-control lab](../../labs/transport/quic-flow-control.html) supplies the first native-style experiment.

## Published path and assessment checkpoints

| Stage | Foundation | Demonstrate | Evidence |
| --- | --- | --- | --- |
| 1. Bytes and framing | Explain a byte stream, message boundaries, length-prefix framing and partial reads. | Predict how one fragmented read is reassembled and identify the boundary that rejects a malformed length. | Transport puzzles 1–2 and a saved trace with input bytes, offsets and decoded frames. |
| 2. Flow control and congestion | Separate receiver credit from congestion-window pressure and application back-pressure. | Predict which sender stalls when stream and connection credit differ; change one limit and defend the new result. | [QUIC flow-control lab](../../labs/transport/quic-flow-control.html), its [fixture](../../labs/transport/quic-flow-control.py) and [recording](../../labs/transport/quic-flow-control-output.txt). |
| 3. Loss, retry and ordering | Distinguish retransmission, duplicate delivery, stream ordering and request idempotency. | Inject one lost packet and show why the application must not perform a non-idempotent effect twice. | Transport retry exercise plus a trace containing packet number, stream offset, operation ID and final effect count. |
| 4. Security boundary | Explain authenticated encryption, key phases, certificate validation and endpoint identity without treating encryption as authorization. | Cause a certificate/name failure and a valid-but-unauthorized request; identify the different evidence and repair each at its correct boundary. | Transport security exercise, TLS/PKI path and a redacted handshake trace. |
| 5. Production diagnosis | Correlate DNS, connect, handshake, queue, retransmission, peer-credit and application timings. | Change one network or peer condition, predict the changed timing/counter and prove the user-visible contract. | A clean run, one injected failure, one repair and a comparison table with environment and limits. |

## Dependency ladder

1. Learn framing and offsets before interpreting packet captures.
2. Learn receiver credit before diagnosing a stalled stream; a bigger per-stream limit cannot create connection-wide credit.
3. Learn duplicate-safe operations before adding retries.
4. Learn identity and authorization separately before calling an encrypted request secure.
5. Only then diagnose an end-to-end request with independent timing evidence.

## Completion

The course is complete for this roadmap when the learner can reproduce the lab from a clean environment, change the send order and one flow-control limit, explain the result from counters, and transfer the method to an unfamiliar trace. A simulated fixture does not establish performance on a real network, a QUIC implementation or a production proxy. Those remain explicit field gates.

Sources: [RFC 9000 §4, Flow Control](https://www.rfc-editor.org/rfc/rfc9000.html#section-4), [RFC 9000 §12, Packet Protection](https://www.rfc-editor.org/rfc/rfc9000.html#section-12), and the existing course's linked primary sources.
