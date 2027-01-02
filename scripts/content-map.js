'use strict';

// One set of links for the article archive, course search and related reading.
// All hrefs are relative to the project root and use the public URL spelling.
const fs = require('node:fs');
const path = require('node:path');
const { ROOT, SRC, parseFrontmatter } = require('./build-learning');

const topics = {
  ai: 'AI & MCP', android: 'Android', accessibility: 'Accessibility',
  kotlin: 'Kotlin & Gradle', backend: 'Backend', testing: 'Testing',
};

const tools = 'llm/chapter-tools-reusable-teaching-routines-and-production-behavior';
const semantics = 'compose/chapter-trace-identity-effects-and-accessible-output#lesson-3';
const retry = 'sysdesign/retry-without-charging-twice';
const kafka = 'system-design/chapter-follow-a-record-through-apache-kafka';

// Preserve the puzzles named in Markdown. Other related lessons are optional
// reading, not prerequisites. Resolve puzzle numbers from their stable slugs.
const connections = {
  'agent-handoff': ['llm/chapter-hand-off-unfinished-work#lesson-1', 'llm/chapter-hand-off-unfinished-work#lesson-2', 'llm/chapter-hand-off-unfinished-work#lesson-3', 'llm/chapter-automate-a-review-safely#lesson-3'],
  'the-901st-second': ['llm/chapter-review-the-patch-and-its-tests#lesson-2', 'testing/where-the-right-answer-comes-from', 'testing/mutation-testing'],
  'review-a-coding-agent': ['llm/chapter-brief-a-coding-agent#lesson-1', 'llm/chapter-diagnose-a-bug-with-an-agent#lesson-2', 'llm/chapter-choose-how-much-to-delegate#lesson-4', 'llm/chapter-steer-a-coding-session#lesson-2', 'llm/chapter-automate-a-review-safely#lesson-1'],
  'ai-agent-mcp-queue': ['backend-ops/cache', tools + '#lesson-1'],
  'android-talkback-selection': [semantics],
  'appfunctions-are-bound-services': ['android/inside-a-binder-call'],
  'gradle-test-fixtures': ['kmp/dependencies-per-source-set'],
};
const details = new Map();
function lesson(ref) {
  const [course, slug] = ref.split('/');
  const dir = path.join(ROOT, '_course', course);
  let title, route;
  if (slug.startsWith('chapter-')) {
    const [name, fragment] = slug.split('#lesson-');
    const chapters = JSON.parse(fs.readFileSync(path.join(dir, 'topics.json'), 'utf8'));
    const chapter = chapters.find(c =>
      'chapter-' + c.title.toLowerCase().replace(/[^a-z0-9]+/g, '-').replace(/^-|-$/g, '') === name);
    title = chapter?.lessons[Number(fragment) - 1]?.title;
    route = slug;
  } else {
    const file = fs.readdirSync(dir).find(f => f.replace(/^\d+-/, '') === slug + '.md');
    if (file) {
      title = fs.readFileSync(path.join(dir, file), 'utf8').match(/^title:\s*(.+)$/m)?.[1];
      route = file.slice(0, -3);
    }
  }
  if (!title) throw new Error('Unresolved lesson in article or lab links: ' + ref);
  const href = 'course/' + course + '/' + route;
  details.set(href, { title, course: JSON.parse(fs.readFileSync(path.join(dir, 'course.json'), 'utf8')).title });
  return href;
}

const articles = fs.readdirSync(SRC).filter(f => f.endsWith('.md') && f !== 'README.md').map(file => {
  const slug = file.slice(0, -3);
  const { meta } = parseFrontmatter(fs.readFileSync(path.join(SRC, file), 'utf8'), file);
  const tags = [...meta.tags];
  if (slug === 'android-talkback-selection') tags.push('TalkBack');
  if (slug === 'one-tap-two-trips') tags.push('retry', 'idempotency', 'SQLite');
  const categories = {
    ai: ['ai', 'ai tools', 'mcp'], android: ['android', 'mobile'], accessibility: ['accessibility'],
    kotlin: ['kmp', 'kotlin', 'gradle'], backend: ['backend', 'caching', 'sqlite'], testing: ['testing', 'playwright'],
  };
  return {
    type: 'article', href: 'learning/' + slug, title: meta.title, summary: meta.summary, date: meta.date, tags,
    topics: Object.keys(categories).filter(k => tags.some(t => categories[k].includes(t.toLowerCase()))),
    lessons: [...(meta.blocks || []), ...(connections[slug] || [])].map(lesson),
  };
}).sort((a, b) => b.date.localeCompare(a.date) || a.href.localeCompare(b.href));

function experiment(id, date, title, summary, groups, tags, links) {
  return { type: 'experiment', href: 'measured/' + id + '/', date, title, summary, topics: groups, tags, lessons: links.map(lesson) };
}
const experiments = [
  experiment('005-compose-accessibility', '2026-12-21', 'Two identical buttons. One accessibility bug.',
    'Can a code reviewer spot a missing button label from a screenshot? Compare 24 blind reviews with and without the Compose component tree.',
    ['ai', 'android', 'accessibility', 'testing'], ['Android CLI', 'Compose', 'TalkBack', 'Codex', 'semantics'], [semantics]),
  experiment('006-mcp-preview', '2026-12-21', 'My MCP tool made a fixed button look broken',
    'A smaller response hid the accessible name of a Compose button. See which part of the tree the tool needed to return.',
    ['ai', 'android', 'accessibility', 'testing'], ['MCP', 'Python', 'Compose', 'TalkBack', 'semantics'], [tools + '#lesson-1', semantics]),
  experiment('007-rollback', '2026-12-21', 'The rollback test passed. Then we ran without a Java compiler.',
    'A database migration passed three tests on a full JDK. See what happened when H2 tried to install the trigger in production-like conditions.',
    ['ai', 'backend', 'testing'], ['Java', 'JVM', 'H2', 'SQL', 'Codex', 'migration'], ['backend-ops/migrate', 'jvm/classpath-modulepath']),
  experiment('004-ai-written-tests', '2026-12-06', 'Your AI writes tests for the code, not for what the code should do',
    'In seven of eight runs an agent wrote a test that accepted a real bug. Inspect the assertion and see what changed with a written specification.',
    ['ai', 'testing', 'kotlin'], ['Kotlin', 'mutation testing', 'property-based testing'],
    ['testing/where-the-right-answer-comes-from', 'testing/mutation-testing', 'testing/property-based-testing']),
  experiment('001-caveman', '2026-12-06', 'Does the caveman skill beat “Be concise.”?',
    'Compare the word count, billed tokens and correctness of 42 answers to the same seven coding tasks.',
    ['ai'], ['Claude Code', 'skills', 'prompts', 'tokens'], [tools + '#lesson-2']),
];

function lab(route, title, summary, tags, links, challenges = []) {
  return { type: 'lab', href: 'labs/' + route, title, summary, tags, challenges, lessons: links.map(lesson) };
}
const labs = [
  lab('still-green/', 'Still Green · Break the app, then catch the bug', 'Make two phones claim the last parking spot in four moves. Then catch the bug.',
    ['race condition', 'parking', 'concurrency', 'mutation testing', 'test coverage'],
    ['testing/mutation-testing', semantics, retry, 'system-design/conditional-write', 'backend-ops/cache'], [
      { id: 'orders', title: 'Orders', summary: 'Make the shop bot mix up a jacket and shoes.', tags: 'cache key order status' },
      { id: 'search', title: 'Search', summary: 'Break the button for a screen reader.', tags: 'Android Compose TalkBack accessibility' },
      { id: 'trip', title: 'Mileage', summary: 'One 7 km drive. Can the phone tell whether it counted twice?', tags: 'trip retry idempotency 504 SQLite' },
    ]),
  lab('parking-design/', 'Reservation lab', 'Send two requests for the last parking space and inspect what the database saved.',
    ['system design', 'race', 'SQL', 'concurrency'], ['system-design/conditional-write', 'system-design/retry-identity']),
  lab('parking-design/cases.html', 'Three system design reviews', 'Work through a design prompt, then compare your decisions with the review.',
    ['interview', 'scaling', 'tradeoffs'], ['system-design/design-review']),
  lab('offline-sync/', 'Two offline edits', 'Change the same record on two phones, reconnect them and compare the results.',
    ['offline', 'sync', 'conflicts'], ['sysdesign/the-database-is-the-truth']),
  lab('missing-trip/', '14 km. One trip is missing.', 'The distance is correct but one drive is missing. Change the retry key and check the saved rows.',
    ['SQLite', 'retry', 'idempotency', 'mileage'], [retry]),
  lab('trip-receipts/', 'Why did the AI miss a duplicate?', 'A 7 km drive appears twice. Check six replies against the mileage log to find the mix-up.',
    ['MCP', 'AI', 'Python', 'cache', 'SQLite', 'mileage'], [tools + '#lesson-1', retry]),
  lab('tls-pinning/', 'Why would a valid certificate fail?', 'Predict which HTTPS connections succeed when a certificate changes.',
    ['TLS', 'certificate pinning', 'OpenSSL', 'security'], ['security/tls-the-blocks-together']),
  lab('backend-workbench/', 'Backend operations workbench', 'Change one condition in a service and compare the outcome with your prediction.',
    ['backend', 'HTTP', 'retries', 'cache'], ['backend-ops/request']),
  lab('jvm-workbench/', 'JVM fundamentals workbench', 'Trace a Java request that stops responding and check what the thread is waiting for.',
    ['JVM', 'Java', 'JDBC', 'locks'], ['jvm/class-file']),
  lab('read-path/top-three.html', 'Can the top three be exact when a shard is late?', 'Check the reported ranking against all shard rows and test two faulty score bounds.',
    ['System design', 'scatter/gather', 'ranking', 'HTTP'], ['system-design/chapter-design-a-search-across-independent-shards#lesson-3']),
  lab('sql/bookmark-feed-snapshot.html', 'Can a fast second page repeat a bookmark?', 'Export bookmarks from two PostgreSQL pages during inserts, updates and deletes. Compare the exact rows.',
    ['SQL', 'PostgreSQL', 'pagination', 'snapshot isolation'], ['backend-ops/chapter-reading-production-evidence#lesson-6']),
  lab('sql/bookmark-vacuum.html', 'Why can a read-only export keep old rows on disk?', 'Keep a snapshot open during committed updates, observe PostgreSQL vacuum retention, then compare the cleanup after commit.',
    ['SQL', 'PostgreSQL', 'VACUUM', 'row versions', 'MVCC'], ['backend-ops/chapter-reading-production-evidence#lesson-7']),
  lab('sql/bookmark-feed-contention.html', 'Can a correct feed still exceed its read budget?', 'Check exact rows under competing writes, compare index access and repeat with a midpoint checkpoint.',
    ['SQL', 'PostgreSQL', 'indexes', 'contention', 'WAL'], ['backend-ops/chapter-reading-production-evidence#lesson-8']),
  lab('transport/quic-flow-control.html', 'Which QUIC limit stopped the stream?', 'Predict two stream sends, repair the binding credit limit and reverse their order in a deterministic byte-accounting model.',
    ['QUIC', 'HTTP/3', 'flow control', 'networking'], ['transport/chapter-debug-a-connection-from-observable-evidence#lesson-1']),
  lab('kafka-replay/replica-failover.html', 'Will Kafka accept a write with one in-sync replica?', 'Stop a leader and then a follower. Compare read availability with protected and leader-only writes.',
    ['Kafka', 'replication', 'leader failover', 'ISR'], [kafka + '#lesson-15']),
  lab('kafka-replay/broker-outbox.html', 'Can a producer restart charge the same event twice?', 'Restart a local Kafka broker, resend two outbox events, and verify exact bills and receipt IDs.',
    ['Kafka', 'outbox', 'retry', 'SQLite'], [kafka + '#lesson-14']),
  lab('kafka-replay/receipt.html', 'Did we add the charge twice?', 'Repeat a shipment event and compare three ways of handling it in PostgreSQL.',
    ['Kafka', 'replay', 'SQL', 'idempotency'], [kafka + '#lesson-3']),
  lab('kafka-replay/handoff.html', 'What does a replacement Kafka consumer read?', 'Stop a consumer before or after it saves its offset, then inspect the next delivery.',
    ['Kafka', 'replay', 'handoff', 'offset'], [kafka + '#lesson-5']),
  lab('kafka-replay/rebuild.html', 'Which price did we show at noon?', 'Rebuild a price list from Kafka and catch a wrong price that passes a row count.',
    ['Kafka', 'replay', 'partitions', 'offset', 'cache', 'compare-and-set'], [kafka + '#lesson-4', kafka + '#lesson-8']),
  lab('kafka-replay/rebuild.html#partition-scope', 'Which partition keeps the latest price?', 'Run actual compaction in two partitions and show why splitting one product key makes the replay order matter.',
    ['Kafka', 'compaction', 'partition routing', 'tombstone'], [kafka + '#lesson-4', kafka + '#lesson-7']),
  lab('kafka-replay/handoff.html#claim-recovery', 'Can a delayed claim steal a recovered partition?', 'Stop an assigned consumer around a SQLite ownership commit and check the delayed claim against the reopened epoch.',
    ['Kafka', 'consumer group', 'SQLite', 'fencing', 'crash recovery'], [kafka + '#lesson-13']),
];

function relatedTo(route) {
  const key = route.replace(/^\//, '').replace(/\.html(?=#|$)/, '');
  return [...articles, ...experiments].filter(item => item.lessons.some(href =>
    key.endsWith('/') ? href.startsWith(key) : href === key || href.startsWith(key + '#')));
}
module.exports = { articles, experiments, labs, topics, relatedTo, lessonDetails: href => details.get(href) };
