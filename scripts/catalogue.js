'use strict';

const fs = require('node:fs');
const path = require('node:path');
const { ROOT, esc } = require('./build-learning');
const DS = require('./design-system');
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

function exerciseDirectory(courses) {
  const byId = new Map(courses.map(c => [c.id, c]));
  const links = courseGroups(byId.keys()).flatMap(group => group.courses).map(id => {
    const { meta, chapters, projectLabel } = byId.get(id);
    const count = chapters.reduce((total, chapter) => total + chapter.lessons.length, 0);
    const label = count ? `${count} exercise${count === 1 ? '' : 's'} · ${projectLabel}` : 'Final project only';
    return `<li><a href="${esc(id)}/#practice">${esc(meta.title)}</a> <span class="small">${label}</span></li>`;
  });
  const directory = DS.render('disclosure', 'plain', {
    labelHtml: 'Course exercises',
    bodyHtml: `<ul>${links.join('')}</ul>`,
  });
  return `<div class="catalog-exercises">${directory}</div>`;
}

function labDirectory(labs) {
  // Use the first linked lesson as the lab's home. Other lessons can still
  // link to the same lab without duplicating it in the directory.
  const courseId = lab => lab.lessons[0]?.split('/')[1];
  const groups = courseGroups(labs.map(courseId));
  const sections = groups.map(group => {
    const title = group.id === 'more' ? 'More labs' : group.title;
    const links = labs.filter(lab => group.courses.includes(courseId(lab))).map(lab => {
      const context = lab.href === 'labs/sql/bookmark-feed-snapshot.html'
        ? 'Local run · PostgreSQL 17 and Python 3.10+'
        : lab.tags.slice(0, 3).join(' · ');
      return `<li><a href="../${esc(lab.href)}">${esc(lab.title)}</a> <span class="small">${esc(context)}</span></li>`;
    }).join('');
    return `<div><h3>${esc(title)}</h3><ul>${links}</ul></div>`;
  });
  return `<section class="catalog-labs" id="labs" aria-labelledby="labs-heading">
        <h2 id="labs-heading">Practice labs</h2>
        <p>Try a standalone case without starting a course.</p>
        <div class="lab-groups">${sections.join('\n        ')}</div>
      </section>`;
}

function searchRows(courses, related) {
  function row(kind, href, title, summary, tags = '', context = '', scope = '') {
    const label = context ? `${kind} · ${context}` : kind;
    const topics = scope ? ` data-scope="${esc(scope)}"` : '';
    return `<li data-kind="${kind}"${topics} data-tags="${esc(tags)}" data-summary="${esc(summary)}"><a href="${esc(href)}">${esc(title)}</a> <span class="small">${esc(label)}</span></li>`;
  }
  // Only an explicit format query should match the entire course or path.
  const courseScope = id => `${id} ${catalog.aliases[id] || ''}`.trim();
  const labScope = item => [...new Set(item.lessons.map(link => link.split('/')[1]))].map(id => {
    const group = catalog.groups.find(group => group.courses.includes(id));
    return `${courseScope(id)} ${group?.title || ''}`;
  }).join(' ');
  const rows = [];
  for (const { id, meta, puzzles, chapters, project } of courses) {
    const aliases = catalog.aliases[id] || '';
    rows.push(row('Course', id + '/', meta.title, catalog.descriptions[id] || meta.intro, aliases, '', courseScope(id)));
    for (const p of puzzles) {
      rows.push(row('Lesson', id + '/' + p.slug, p.meta.title, p.meta.summary, aliases, meta.title));
    }
    // Keep aliases searchable without letting every exercise and project
    // outrank the opening lessons on a broad query such as "KMP".
    for (const chapter of chapters) {
      chapter.lessons.forEach((entry, i) =>
        rows.push(row('Exercise', `${id}/${chapter.slug}#lesson-${i + 1}`, entry.title,
          `${aliases} ${chapter.title} ${entry.explanation}`, 'practice exercises', meta.title, courseScope(id))));
    }
    rows.push(row('Project', id + '/final-project', project.title, `${aliases} ${project.brief}`,
      'final projects', meta.title));
  }
  for (const item of related) {
    const kind = item.type[0].toUpperCase() + item.type.slice(1);
    rows.push(row(kind, '../' + item.href, item.title, item.summary, item.tags.join(' '), '',
      kind === 'Lab' ? labScope(item) : ''));
    for (const challenge of item.challenges || []) {
      rows.push(row(kind, '../' + item.href + '#' + challenge.id, 'Still Green · ' + challenge.title,
        challenge.summary, challenge.tags));
    }
  }
  return rows.join('');
}

module.exports = { homeCoursePaths, courseGroups, exerciseDirectory, labDirectory, searchRows };
