---
title: Who can confirm a write when regions cannot talk?
short: Who can confirm a write when regions cannot talk?
summary: Follow one confirmed reservation after messages stop between three server processes.
takeaway: A former leader cannot confirm a new shared decision after it loses contact with a majority. An eligible new leader can use matching majority copies to continue one history and later replace the isolated member's unconfirmed conflict.
---

## The problem

Three server processes—A, B and C—store copies of the same numbered list of decisions. A coordinates new decisions. There is one parking space left.

Ada asks for it. A durably stores Ada's grant as decision 1 and sends the same decision to B. After A and B have durably stored it, A confirms Ada's reservation. Then the network stops messages between A and the pair B–C. Ben reaches A and asks for the same space.

A still remembers being the coordinator. May it confirm Ben's request?

The diagram calls a numbered leadership period a term. A no-op is a stored decision that deliberately changes no parking data.

## See it

```diagram consensus
```

Stop at step 2. Ada already received success. Predict what A may tell Ben after the cut.

## The building block

A **network split** means some members can still run but cannot exchange messages across the cut. Each member stores the numbered decision list and may vote in an election. A **majority** is more than half of all members: two of three, or three of five. A **leader** is the member elected to coordinate new entries during one term.

The numbered list is a **replicated log**. Each saved decision is one entry in that log. An entry is **committed** when the protocol has enough evidence that later leaders must preserve it. Here “committed” describes a log entry; it does not mean a Git commit. A client success is therefore stronger than “one member wrote some bytes”: it promises that this operation belongs to the shared history.

Before the cut, A and B durably store Ada's grant at position 1. Two members form a majority of three, so A can commit it, tell B the new commit position and reply success. After the cut, A has only its own vote. It may append Ben's grant locally, but it cannot commit that entry or reply success. It must return unavailable, time out or redirect if it knows a reachable leader.

B and C can still exchange messages. B's list contains Ada's committed entry; C's list is behind. C may vote for B because B's list is at least as up to date. Together they elect B for term 8. B appends a term-8 no-op locally. C first rejects position 2 because it lacks position 1. B then uses the matching preceding position to bring C through both Ada at position 1 and the no-op at position 2. Once B and C durably store that complete prefix, B commits the no-op. In this trace Ada was already committed; the no-op demonstrates that the new leader can commit a current-term entry and continue the same history. B sees zero free spaces and rejects Ben.

When communication returns, A cannot merge its uncommitted Ben entry beside B's decision at the same position. B checks that position 1 and its term match, deletes A's conflicting entries from position 2 onward and sends its own entries from there. Ada remains the only confirmed owner.

| Moment | A | B | C | Client reply |
| --- | --- | --- | --- | --- |
| Before cut | 1: Ada, committed | 1: Ada, committed | empty | Ada: success |
| During cut | 2: Ben, uncommitted | 1: Ada | empty | Ben at A: unavailable |
| New term | isolated | 1: Ada; 2: no-op, committed | 1: Ada; 2: no-op | Ben at B: sold out |
| After repair | 1: Ada; 2: no-op | same | same | only Ada has success |

This is the behavior that the name **consensus** summarizes: the members preserve one ordered history despite delays and failures. A majority count is necessary here, but counting arbitrary replies is not the whole protocol. A member must durably remember its term, its vote and its log before replying. The election comparison, the preceding-position check and the commit rule stop an old or incomplete history from becoming the shared one.

### Why the majority matters

Every majority of the same unchanged group of members overlaps every other majority. With A+B before the cut and B+C after it, B is in both groups. Raft adds the log comparison to ensure a candidate cannot win B's vote with an older history.

The consequence is deliberate unavailability. The isolated minority cannot both accept every write and preserve one shared order. In etcd's documented split behavior, the majority side can continue operations that require agreement; the minority cannot commit writes or safely serve reads that promise the latest committed value.

## Run the split

The [complete runnable Python fixture](../../labs/consensus/split.py) models the full safe and unsafe histories. The small function below models only the copy-count condition. It does not elect a leader or verify matching prefixes:

```python
def may_confirm(member_count, matching_copies):
    required = member_count // 2 + 1
    return matching_copies >= required

ada = may_confirm(member_count=3, matching_copies=2)  # True: A + B
ben = may_confirm(member_count=3, matching_copies=1)  # False: A alone
```

Run the full history:

```sh
python3 labs/consensus/split.py
```

It reports:

```text
before_split committed=1 confirmations=ada
isolated_a copies_for_ben=1 required=2 ben=unavailable
majority_side leader=B term=8 committed=2 free=0
after_heal confirmations=ada history=grant:ada,no-op
```

Now inject the failure:

```sh
python3 labs/consensus/split.py --unsafe-minority-ack
```

A incorrectly tells Ben that the reservation is confirmed after storing one copy. When the network heals, B's committed entry replaces A's conflict. The final output records success for both names, but the shared history contains only Ada's grant and the no-op. Ben possesses a success reply for a reservation that does not exist. This is why acknowledgement policy is part of correctness, not only availability.

Test a five-member group separately:

```sh
python3 labs/consensus/split.py --members 5 --matching-copies 2
python3 labs/consensus/split.py --members 5 --matching-copies 3
```

With five configured members, two matching durable copies are insufficient. Three matching copies can let the current-term leader commit the entry; mere reachability is not evidence that any entry was stored. A three-member group needs two copies and can lose one member while retaining a majority. A four-member group needs three copies and can still lose only one member while retaining a majority.

## Go deeper: which history may win an election?

A candidate does not become safe merely by starting a newer term. Voters compare the last stored entry's term first, then its position. B's last entry has term 3 and position 8. Predict each independent candidate:

```sql run
WITH voter(last_term, last_position) AS (VALUES (3, 8)),
candidate(example, last_term, last_position) AS (
  VALUES ('1. Longer, older term', 2, 9),
         ('2. Same term, shorter', 3, 7),
         ('3. Same term, tied', 3, 8)
)
SELECT example, candidate.last_term, candidate.last_position,
       CASE WHEN (candidate.last_term, candidate.last_position)
                  >= (voter.last_term, voter.last_position)
            THEN 'grant vote' ELSE 'deny vote' END AS b_decides
FROM candidate CROSS JOIN voter
ORDER BY example;
```

The results are deny, deny, grant. Changing the first candidate's position from 9 to 90 still loses because term 2 is older than term 3. Changing only its last-entry term from 2 to 3 makes it eligible for B's vote. This program isolates the log comparison; a real voter also checks the requested term and whether it already voted in that term.

## Go deeper: why a current-term entry comes first

An established Raft leader advances its commit position by counting matching copies of an entry from its current term. It does not directly commit an older-term entry merely because that older entry appears on a majority. Once a current-term entry is committed, matching earlier entries become committed with it.

```python
def can_advance(index, entry_term, leader_term, matched_through):
    required = len(matched_through) // 2 + 1
    copies = sum(position >= index for position in matched_through)
    return entry_term == leader_term and copies >= required

print(can_advance(8, 3, 4, [8, 8, 6]))  # False: older-period entry
print(can_advance(9, 4, 4, [9, 8, 6]))  # False: one copy
print(can_advance(9, 4, 4, [9, 9, 6]))  # True: current period, two copies
```

This deliberately models one unchanged group of members and an already elected leader. It does not implement timeouts, message transport, durable files, changes to the member group or removal of old log entries.

## Try it

1. Run the safe fixture and identify the exact line after which Ada may trust success.
2. Run the unsafe acknowledgement mode. Explain why the final counter alone would miss the broken promise to Ben.
3. Run the two five-member checks. Predict the answer before each command.
4. Follow the repair in the output: identify A's conflicting term-7 entry and B's term-8 replacement at the same position.

Pass when you can point to one stored entry and separately answer: who has it, whether it is committed, whether a client was told success and what happens to it after reconnection.

### Production extension: fence the old writer

The [PostgreSQL promotion lab](https://pachulski.dev/labs/parking-design/#failover) uses promotion rather than implementing Raft. Its missing production step is fencing: making the former writer unable to store or acknowledge another write after a replacement starts. Retain every client acknowledgement and prove the former writer is blocked before the replacement confirms writes.

## Check yourself

- Ada received success after A and B stored decision 1. A is then isolated. What may A tell Ben about a new shared grant?::*Unavailable or timeout||Success because A was the previous leader >> Previous leadership supplies no second vote after the cut. >> the-building-block::A needs a majority before confirming a new shared decision.
- Five members are configured and only two hold matching durable copies of a new entry. Can the leader confirm it?::Yes, two copies are enough >> Two is not more than half of five. >> run-the-split||*No, it needs three::A majority of five is three matching copies.
- What happens to A's conflicting, uncommitted entry after B's history wins and communication returns?::*The new leader replaces the conflicting suffix||Both entries remain at the same position >> One ordered log cannot contain two decisions at one position. >> the-building-block::The committed history keeps one entry at each position.

## Sources

- [Ongaro and Ousterhout · In Search of an Understandable Consensus Algorithm](https://web.stanford.edu/~ouster/cgi-bin/papers/raft-extended.pdf), especially Figure 2 and sections 5.2–5.4 — “A candidate must contact a majority of the cluster in order to be elected.”
- [etcd · Failure modes](https://etcd.io/docs/v3.6/op-guide/failures/) — “The majority side becomes the available cluster and the minority side is unavailable.”
- Martin Kleppmann and Chris Riccomini, [Designing Data-Intensive Applications, 2nd edition · Chapter 10](https://www.oreilly.com/library/view/designing-data-intensive-applications/9781098119058/ch10.html) — the broader treatment of linearizability, the cost of replication and consensus guided the separation between the client promise and the mechanism.
