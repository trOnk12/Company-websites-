-- Run in a disposable PostgreSQL 17 database:
-- psql -X -v ON_ERROR_STOP=1 -f bookmark-feed-plan.sql
-- Add -v show_plans=1 to print the full JSON plans.
BEGIN;

CREATE TEMP TABLE feed_bookmark (
    id bigint NOT NULL,
    owner_id integer NOT NULL,
    created_at timestamp NOT NULL,
    title text NOT NULL
) ON COMMIT DROP;

INSERT INTO feed_bookmark
SELECT id, CASE WHEN id <= 10000 THEN 99 ELSE 1 END,
       timestamp '2026-01-01' + (id / 4) * interval '1 second',
       'Bookmark ' || id
FROM generate_series(1, 1000000) AS ids(id);

CREATE INDEX feed_recent ON feed_bookmark (created_at DESC, id DESC);
ANALYZE feed_bookmark;

-- Use the same SQL text for the measured plan and the correctness check.
CREATE FUNCTION pg_temp.feed_query(owner integer) RETURNS text
LANGUAGE sql AS $$
    SELECT format(
        'SELECT id, created_at, title FROM pg_temp.feed_bookmark
         %s ORDER BY created_at DESC, id DESC LIMIT 20',
        CASE WHEN owner IS NULL THEN '' ELSE format('WHERE owner_id = %s', owner) END
    )
$$;

CREATE FUNCTION pg_temp.capture_feed(owner integer, sample text)
RETURNS TABLE (scenario text, plan jsonb, ids bigint[])
LANGUAGE plpgsql AS $$
BEGIN
    EXECUTE 'EXPLAIN (ANALYZE, BUFFERS, FORMAT JSON) ' || pg_temp.feed_query(owner) INTO plan;
    EXECUTE 'SELECT array_agg(id ORDER BY created_at DESC, id DESC) FROM ('
            || pg_temp.feed_query(owner) || ') AS result' INTO ids;
    scenario := sample;
    RETURN NEXT;
END;
$$;

CREATE TEMP TABLE feed_evidence ON COMMIT DROP AS
SELECT * FROM pg_temp.capture_feed(1, '1. common owner, time index');
INSERT INTO feed_evidence
SELECT * FROM pg_temp.capture_feed(99, '2. rare owner, time index');

CREATE INDEX feed_owner_recent ON feed_bookmark (owner_id, created_at DESC, id DESC);
INSERT INTO feed_evidence
SELECT * FROM pg_temp.capture_feed(99, '3. rare owner, owner-first index');
INSERT INTO feed_evidence
SELECT * FROM pg_temp.capture_feed(NULL, '4. all owners, both indexes');

CREATE TEMP VIEW feed_summary AS
SELECT scenario,
       plan->0->'Plan'->'Plans'->0->>'Index Name' AS index_name,
       plan->0->'Plan'->'Plans'->0->>'Index Cond' AS index_condition,
       (plan->0->'Plan'->>'Actual Rows')::integer AS returned,
       COALESCE((plan->0->'Plan'->'Plans'->0->>'Rows Removed by Filter')::bigint, 0) AS removed,
       COALESCE((plan->0->'Plan'->>'Local Hit Blocks')::bigint, 0)
         + COALESCE((plan->0->'Plan'->>'Local Read Blocks')::bigint, 0) AS local_blocks,
       (plan->0->>'Execution Time')::numeric AS execution_ms,
       ids
FROM feed_evidence;

SELECT scenario, index_name, index_condition, returned, removed, local_blocks, execution_ms
FROM feed_summary
ORDER BY scenario;

\if :{?show_plans}
SELECT scenario, jsonb_pretty(plan) AS full_plan FROM feed_evidence ORDER BY scenario;
\endif

DO $$
DECLARE
    common record;
    rare record;
    repaired record;
    global_feed record;
BEGIN
    SELECT * INTO STRICT common FROM feed_summary WHERE scenario LIKE '1.%';
    SELECT * INTO STRICT rare FROM feed_summary WHERE scenario LIKE '2.%';
    SELECT * INTO STRICT repaired FROM feed_summary WHERE scenario LIKE '3.%';
    SELECT * INTO STRICT global_feed FROM feed_summary WHERE scenario LIKE '4.%';

    IF common.returned <> 20 OR rare.returned <> 20 OR repaired.returned <> 20 OR global_feed.returned <> 20
       OR common.ids IS DISTINCT FROM ARRAY(SELECT generate_series(1000000::bigint, 999981, -1))
       OR rare.ids IS DISTINCT FROM ARRAY(SELECT generate_series(10000::bigint, 9981, -1))
       OR repaired.ids IS DISTINCT FROM rare.ids
       OR global_feed.ids IS DISTINCT FROM common.ids THEN
        RAISE EXCEPTION 'The result lists did not match their expected IDs and order';
    END IF;
    IF common.index_name IS DISTINCT FROM 'feed_recent' OR common.removed <> 0
       OR rare.index_name IS DISTINCT FROM 'feed_recent' OR rare.removed <> 990000 THEN
        RAISE EXCEPTION 'Unexpected baseline: rerun with -v show_plans=1 to inspect the plans';
    END IF;
    IF repaired.index_name IS DISTINCT FROM 'feed_owner_recent'
       OR repaired.index_condition IS NULL OR repaired.removed <> 0
       OR repaired.local_blocks NOT BETWEEN 1 AND 64 OR rare.local_blocks <= 64 THEN
        RAISE EXCEPTION 'Expected the owner-first index to bring the rare lookup within 64 local blocks';
    END IF;
    IF global_feed.index_name IS DISTINCT FROM 'feed_recent' OR global_feed.removed <> 0 THEN
        RAISE EXCEPTION 'Expected the global feed to use the time-first index';
    END IF;
END;
$$;

SELECT scenario, execution_ms <= 20 AS within_example_20_ms_budget
FROM feed_summary
ORDER BY scenario;

ROLLBACK;
