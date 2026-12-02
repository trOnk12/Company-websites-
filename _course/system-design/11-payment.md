---
title: What happens when payment succeeds after the hold expires?
short: What happens when payment succeeds after the hold expires?
summary: Follow one seat hold, one late charge and one refund whose reply is lost.
takeaway: A late charge must not reclaim a released seat. Save one refund obligation, then keep it pending until the payment provider confirms the refund outcome.
---

## The problem

At 10:00, Ada starts paying for seat B12. The booking service saves `hold-ada`: B12 belongs to Ada until 10:05, but it is not a confirmed booking yet. It also saves the payment provider's identity `charge-91` before asking the provider to charge her.

The provider does charge Ada. Its reply does not reach the booking service.

At 10:05 the booking service still has no confirmed payment result, so the hold expires and B12 becomes free. At 10:06 Ben books B12. At 10:07 a verified message from the provider finally says that `charge-91` succeeded. Assume the service has already checked that the message is authentic; provider-message authentication is outside this lesson.

Should Ada now take B12 from Ben?

## See it

```diagram payment
```

Stop after step 2. Ada's hold has expired. Predict the two decisions the service must preserve if Ben books B12 and `charge-91` then succeeds.

## The building block

A **hold** is a saved, temporary claim on a seat. Its deadline answers one local question: may this service still turn that hold into a booking? It does not answer the provider's separate question: did money move?

The service therefore keeps the two decisions separate:

| Record | At 10:07 | What it proves |
| --- | --- | --- |
| `hold-ada` | *expired* | Ada no longer has a claim on B12. |
| `hold-ben` | *confirmed* | Ben owns B12. |
| `charge-91` | *succeeded* | The provider charged Ada. |
| `refund:charge-91` | *pending* | The service owes work to reverse that charge. It does not yet prove money was returned. |

The late message may update `charge-91`, but it must not change Ben's booking. Instead, the same database transaction inserts one **refund obligation** keyed by `charge-91`. An obligation is a durable promise that the service still owes work. A uniqueness rule on the charge identity makes a repeated success message find the same obligation rather than create another one.

This is a **compensating action**: later work addresses an earlier effect that no longer has its intended business result. It is not a rewind. Ben may already own the seat, so the repair is to refund Ada, not to restore every record to its 10:00 value.

### The refund can also have an unknown outcome

A worker sends a refund request with the stable identity `refund:charge-91`. In this lesson's provider contract, repeating that identity has one effect and the provider lets the service query its status.

The provider completes the refund, but the reply is lost. Locally, the obligation must remain pending. “We sent a request” is not proof that Ada received a refund. The worker queries the same refund identity. Only after the provider reports success may the service mark the obligation complete and tell Ada that the refund completed.

If the provider offers neither a safe repeat identity nor a status query, the service must keep the outcome unresolved and send it for manual reconciliation. Guessing would risk either losing Ada's refund or issuing it twice.

## Run the exact timeline

The [complete Python fixture](../../labs/payments/late_charge.py) uses an in-memory SQLite database for the booking service. Its small fake provider implements only the stated repeat-and-query contract.

```sh
python3 labs/payments/late_charge.py
```

It prints:

```text
10:00 seat=B12 owner=ada hold=pending charge=unknown
10:05 seat=B12 owner=none hold=expired charge=unknown
10:06 seat=B12 owner=ben hold=confirmed
10:07 charge=charge-91 outcome=succeeded ada=refund_pending refund_jobs=1 seat_owner=ben
duplicate charge=charge-91 refund_jobs=1 seat_owner=ben
refund_send id=refund:charge-91 local=pending provider=succeeded reply=lost
reconcile id=refund:charge-91 local=complete provider_calls=1
```

The fourth line is the important split: Ada has no seat, but her successful charge creates refund work while Ben remains the confirmed owner. The duplicate line proves that two deliveries still leave one local obligation and still preserve Ben. The last two lines separate the provider's real result from the booking service's knowledge of it.

Now stop before reconciliation:

```sh
python3 labs/payments/late_charge.py --skip-reconcile
```

The provider has succeeded, yet the final local state remains pending because the reply was lost. This is not a contradiction: the two systems know different facts until the status query completes.

Finally, deliver success before the deadline:

```sh
python3 labs/payments/late_charge.py --before-expiry
```

At 10:04 the conditional change from pending to confirmed succeeds. Ada keeps B12 and the program creates zero refund obligations. The same payment result needs a different local action because the hold is still valid.

At the exact deadline, the expiry handler and the payment handler must both condition their change on the hold still being pending. The database serializes their conflicting writes, so only one handler changes that row. The loser rereads the resulting confirmed or expired state. Expiry must release the inventory in the same local transaction. The fixture uses fixed times to isolate both possible outcomes; it does not run two concurrent handlers.

## Inspect the local transaction

This smaller database exercise begins after provider verification, Ada's expiry and Ben's booking. It isolates the local duplicate-obligation rule; it does not reproduce the preceding charge-state transaction. Predict the final rows, then run it.

```sql run
CREATE TABLE holds (
  id TEXT PRIMARY KEY,
  seat TEXT NOT NULL,
  driver TEXT NOT NULL,
  state TEXT NOT NULL
);
CREATE TABLE refund_work (
  charge_id TEXT PRIMARY KEY,
  refund_id TEXT NOT NULL UNIQUE,
  state TEXT NOT NULL
);

INSERT INTO holds VALUES
  ('hold-ada', 'B12', 'ada', 'expired'),
  ('hold-ben', 'B12', 'ben', 'confirmed');

-- A verified success for Ada arrives after expiry.
INSERT INTO refund_work VALUES
  ('charge-91', 'refund:charge-91', 'pending')
ON CONFLICT (charge_id) DO NOTHING;

-- The same provider message arrives again.
INSERT INTO refund_work VALUES
  ('charge-91', 'refund:charge-91', 'pending')
ON CONFLICT (charge_id) DO NOTHING;

SELECT id, driver, state FROM holds ORDER BY id;
SELECT charge_id, refund_id, state FROM refund_work;
```

Neither statement updates the holds table, so Ada stays expired and Ben stays confirmed. The primary key permits only one refund row for `charge-91`; `ON CONFLICT ... DO NOTHING` makes the repeated delivery leave that row unchanged. This proves one local obligation. It does not call a payment provider and cannot prove that a refund happened.

## Go deeper: where does “saga” fit?

The name **saga** describes a longer business operation split into local transactions in different services, with explicit recovery when a later step fails. Here the booking database cannot atomically commit together with an external payment provider. The hold, charge result and refund progress therefore need saved identities and states that survive a crash.

Do not begin with “use a saga.” Begin with the promises:

1. an expired hold cannot reclaim a seat;
2. each successful late charge creates one refund obligation;
3. duplicate messages do not create duplicate local obligations;
4. a refund is reported complete only from an authoritative provider result;
5. unresolved obligations remain visible for retry, query or human review.

Only then choose orchestration, events, a workflow engine or another implementation. The word does not supply these rules by itself.

## Try it

1. Run the default fixture. Point to the line that proves Ben's booking is preserved and the separate line that proves Ada's money requires work.
2. Run `--skip-reconcile`. Explain why the correct customer message is “refund pending,” even though the fake provider already succeeded.
3. Run `--before-expiry`. Name the one condition that changed and why it removes the refund obligation.
4. In the second SQL insert, change `charge-91` to `charge-92` and `refund:charge-91` to `refund:charge-92`. Predict two refund rows, run it, then explain why two provider identities represent two operations to this database.

Pass when you can keep these four facts separate for any trace: who owns the seat, whether the charge succeeded, whether refund work exists and whether the provider confirmed the refund.

## Check yourself

- Ben owns B12 when Ada's late charge succeeds. What changes?::*Record refund work; keep Ben's seat||Record refund work; take Ben's seat >> The expired hold no longer grants a right to the seat. >> the-building-block::The charge result and the current seat owner are separate decisions.
- The worker sent `refund:charge-91`, but its reply was lost. What may the service claim?::Refund complete >> Sending is not an authoritative outcome. >> run-the-exact-timeline||*Refund pending::Query or safely repeat the same provider operation before reporting completion.
- The same verified success message for `charge-91` arrives twice. What prevents two local refund obligations?::*A uniqueness rule on the charge identity||The five-minute hold deadline >> The deadline decides whether the hold is valid, not whether two messages name the same charge. >> inspect-the-local-transaction::Both deliveries name the same durable charge identity.

## Sources

- [Stripe · Payments for existing customers](https://docs.stripe.com/payments/existing-customers?platform=web&ui=stripe-hosted) — “Triggering fulfillment only from your Checkout landing page is unreliable.” The example uses a delayed server-side result rather than trusting a phone callback.
- [Stripe · Alipay payments](https://docs.stripe.com/payments/alipay) — documents asynchronous refunds and final `refund.updated` or `refund.failed` notifications. The fixture's provider is a teaching model, not a claim that every provider has the same contract.
- [Microsoft Azure Architecture Center · Compensating Transaction](https://learn.microsoft.com/en-us/azure/architecture/patterns/compensating-transaction) — “A compensating transaction doesn't necessarily return the system data to its state at the start.”
- [Microsoft Azure Architecture Center · Saga](https://learn.microsoft.com/en-us/azure/architecture/patterns/saga) — defines a saga as a sequence of local transactions and stresses explicit compensating work when a later step fails.
- Martin Kleppmann and Chris Riccomini, *Designing Data-Intensive Applications*, 2nd ed., O'Reilly, 2026, chapters 8 and 9 — inspiration for separating an external effect from local knowledge and for retrying with stable operation identities. The timeline, database exercise and code here are original.
