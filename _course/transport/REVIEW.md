# TCP to HTTPS review

## 1 January 2027 · QUIC credit model correction

The previously recorded order variation did not reverse the order. The corrected fixture checks five cases: baseline 8/4 KiB, stream-only increase 8/4 KiB, connection increase 8/8 KiB, reversed B/A 8/4 KiB, and reduced initial A send 4/8 KiB. It asserts stream identities, both permitted byte counts, remaining connection credit, and total used. Exact output matched independent execution.

Fresh learner review: 4.5/5 before fixes, predicted every case. The first transfer prompt failed to state that connection credit was exhausted, and the repair comparison needed to make clear the previous stream increase remains in place. Both clarified. The fixture models contiguous new bytes sent once; permitted bytes are not peer acknowledgement. Official [RFC 9000 §4](https://www.rfc-editor.org/rfc/rfc9000.html#section-4) defines stream and connection limits separately. No new diagram. Real QUIC stack, loss, congestion and proxy timings are untested.

Browser regression: 33/33 selected Chromium cases passed across desktop, iPhone-sized and Pixel-sized profiles, including direct access at 320 px without JavaScript, catalogue navigation, and existing practice progress reload/restore. Static course, design, learning and internal-link checks passed (393 pages, 210 practice topics). The full browser suite was not run for this repair.

The independent first pass checked the protocol sequence against IETF RFCs. Follow-up changes clarify why the third TCP message matters, distinguish proof of key possession from service identity, and state when the idealized three-round-trip estimate applies.
