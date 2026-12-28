'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { ROOT, esc } = require('./build-learning');
const catalog = require('../_course/catalog.json');

// Publish exactly the same paths in the portfolio and the course catalogue.
// A new course remains discoverable while it awaits a place in a named group.
function courseGroups(ids) {
  const remaining = new Set(ids);
  const groups = catalog.groups.map(group => ({
    ...group, courses: group.courses.filter(id => remaining.delete(id)),
  })).filter(group => group.courses.length);
  if (remaining.size) groups.push({ id: 'more', title: 'More courses', courses: [...remaining] });
  return groups;
}

function homeCoursePaths() {
  const source = path.join(ROOT, '_course');
  const ids = fs.readdirSync(source).filter(id => fs.existsSync(path.join(source, id, 'course.json')));
  const html = courseGroups(ids).map(group => {
    const topics = group.topics ? `<span>${esc(group.topics)}</span>` : '';
    return `<li><a href="course/#${esc(group.id)}"><strong>${esc(group.title)}</strong>${topics}</a></li>`;
  }).join('\n              ');
  return { html, count: ids.length };
}

function labDirectory(labs) {
  const groups = {
    'Mobile apps & AI': ['still-green', 'offline-sync', 'missing-trip', 'trip-receipts', 'tls-pinning'],
    'Backend & JVM': ['parking-design', 'backend-workbench', 'jvm-workbench', 'sql'],
    'Kafka replay': ['kafka-replay'],
  };
  const sections = Object.entries(groups).map(([title, folders]) => {
    const links = labs.filter(lab => folders.includes(lab.href.split('/')[1]))
      .map(lab => `<li><a href="../${esc(lab.href)}">${esc(lab.title)}</a></li>`).join('');
    return `<div><h3>${esc(title)}</h3><ul>${links}</ul></div>`;
  });
  return `<section class="catalog-labs" id="labs" aria-labelledby="labs-heading">
        <h2 id="labs-heading">Practice labs</h2>
        <div class="lab-groups">${sections.join('\n        ')}</div>
      </section>`;
}

function searchRows(courses, related) {
  function row(kind, href, title, summary, tags = '', context = '') {
    const label = context ? `${kind} · ${context}` : kind;
    return `<li data-kind="${kind}" data-tags="${esc(tags)}" data-summary="${esc(summary)}"><a href="${esc(href)}">${esc(title)}</a> <span class="small">${esc(label)}</span></li>`;
  }
  const rows = [];
  for (const { id, meta, puzzles, chapters } of courses) {
    const aliases = catalog.aliases[id] || '';
    rows.push(row('Course', id + '/', meta.title, catalog.descriptions[id] || meta.intro, aliases));
    const lesson = (slug, title, summary) =>
      rows.push(row('Lesson', id + '/' + slug, title, summary, aliases, meta.title));
    for (const p of puzzles) lesson(p.slug, p.meta.title, p.meta.summary);
    for (const chapter of chapters) {
      chapter.lessons.forEach((entry, i) =>
        lesson(`${chapter.slug}#lesson-${i + 1}`, entry.title, chapter.title + ' ' + entry.explanation));
    }
  }
  for (const item of related) {
    const kind = item.type[0].toUpperCase() + item.type.slice(1);
    rows.push(row(kind, '../' + item.href, item.title, item.summary, item.tags.join(' ')));
    for (const challenge of item.challenges || []) {
      rows.push(row(kind, '../' + item.href + '#' + challenge.id, 'Still Green · ' + challenge.title,
        challenge.summary, challenge.tags));
    }
  }
  return rows.join('');
}

module.exports = { homeCoursePaths, courseGroups, labDirectory, searchRows };
