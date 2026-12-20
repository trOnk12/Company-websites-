-- Run in a new psql session against a disposable PostgreSQL 17 database.
-- The two temporary tables vanish when this session closes.
\set ON_ERROR_STOP on
CREATE TEMP TABLE balance (amount integer NOT NULL);
CREATE TEMP TABLE seen (id text PRIMARY KEY);
INSERT INTO pg_temp.balance VALUES (10);

-- Try a delivery. RETURNING produces a row only for a newly inserted ID.
-- EXISTS gates the addition on that row. Both writes share one statement.
PREPARE deliver(text, integer) AS
WITH accepted AS (
    INSERT INTO pg_temp.seen(id) VALUES ($1)
    ON CONFLICT (id) DO NOTHING
    RETURNING id
)
UPDATE pg_temp.balance SET amount = amount + $2
WHERE EXISTS (SELECT 1 FROM accepted);

-- Check the destination as well as the receipt count after each trial.
CREATE FUNCTION pg_temp.verify(trial text, expected integer, receipts integer)
RETURNS void LANGUAGE plpgsql AS $$
DECLARE
    actual integer;
    ids integer;
BEGIN
    SELECT amount INTO STRICT actual FROM pg_temp.balance;
    SELECT count(*) INTO ids FROM pg_temp.seen;
    IF actual <> expected OR ids <> receipts THEN
        RAISE EXCEPTION '% got total % with % receipts, expected % with %',
            trial, actual, ids, expected, receipts;
    END IF;
    RAISE NOTICE '% total % / receipts %', trial, actual, ids;
END;
$$;

-- A. No receipt. The addition succeeds, then the same delivery returns.
BEGIN;
UPDATE pg_temp.balance SET amount = amount + 3;
UPDATE pg_temp.balance SET amount = amount + 3;
SELECT pg_temp.verify('A. unguarded replay',16,0);
ROLLBACK;

-- B. Store the ID separately and lose the chance to add 3.
BEGIN;
INSERT INTO pg_temp.seen VALUES ('E7');
COMMIT;
EXECUTE deliver('E7',3);
SELECT pg_temp.verify('B. receipt saved alone',10,1);
TRUNCATE pg_temp.seen;

-- C. ROLLBACK models the loss of uncommitted work on disconnect.
BEGIN;
INSERT INTO pg_temp.seen VALUES ('E7');
ROLLBACK;
SELECT pg_temp.verify('C. before retry',10,0);
EXECUTE deliver('E7',3);
SELECT pg_temp.verify('C. retry after rollback',13,1);

-- D. The last statement committed. The reader repeats E7 anyway.
EXECUTE deliver('E7',3);
SELECT pg_temp.verify('D. replay after commit',13,1);

-- E. A different event may add the same amount.
EXECUTE deliver('E8',3);
SELECT pg_temp.verify('E. new event',16,2);
\echo PASS
