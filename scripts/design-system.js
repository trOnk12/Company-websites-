'use strict';

const { esc } = require('./build-learning');

// Render both layouts from the same destinations. Native popovers still work without JavaScript.
function portalNavigation(base, current, lang = 'en') {
  const local = {
    nl: ['Navigatie', 'Ervaring', 'Diensten', 'Cursussen (EN)', 'Artikelen (EN)', 'Contact'],
    pl: ['Sekcje', 'Doświadczenie', 'Usługi', 'Kursy (EN)', 'Artykuły (EN)', 'Kontakt'],
  }[lang];
  const links = [
    ['experience', 'Experience', '#work'], ['services', 'Services', '#services'],
    ['courses', 'Courses', 'course/'], ['articles', 'Articles', 'learning/'], ['contact', 'Contact', '#contact'],
  ];
  const active = current === true ? 'courses' : current === 'learning' ? 'articles' : current;
  const items = links.map(([key, title, route], index) => {
    const english = local && !route.startsWith('#');
    const href = local && !english ? route : base + route;
    return `<li class="nav-${key}"><a href="${esc(href)}"${english ? ' hreflang="en"' : ''}${active === key ? ' aria-current="page"' : ''}>${local ? local[index + 1] : title}</a></li>`;
  }).join('');
  return `<nav class="home-nav portal-nav" aria-label="${local ? local[0] : 'Sections'}">
        <button class="home-menu-trigger" type="button" popovertarget="home-menu">
          <span class="home-menu-icon" aria-hidden="true"></span>Menu
        </button>
        <ul class="home-menu" id="home-menu" popover>${items}</ul>
        <ul class="primary-links">${items}</ul>
      </nav>`;
}

// Offer only equivalent destinations. The booking review is available in PL and NL.
function languageLinks(lang, services) {
  const labels = { en: 'Language', pl: 'Język', nl: 'Taal' };
  const names = { en: 'English', pl: 'Polski', nl: 'Nederlands' };
  const targets = services ? { pl: '/automatyzacja/', nl: '/automatyzacja/nl/' } : { en: '/', pl: '/pl/', nl: '/nl/' };
  const links = Object.entries(targets).map(([code, href]) => code === lang
    ? `<span lang="${code}" aria-current="page">${names[code]}</span>`
    : `<a href="${href}" lang="${code}" hreflang="${code}">${names[code]}</a>`);
  return `<nav class="language-links" aria-label="${labels[lang]}">${links.join(' ')}</nav>`;
}

const components = {
  'site-header': {
    title: 'Site header',
    use: 'Use once per page. Keep Courses and Articles visible on small screens. Local service pages keep their own contact action.',
    variants: ['menu'],
    html: (_, { base, home = false, current = false, services = false, servicePage = 'automatyzacja', brandLink = false, lang = 'en' }, attrs) => `<header class="site-header home-header" ${attrs}>
    <div class="wrap header-inner${home || (services && servicePage === 'automatyzacja') ? ' with-languages' : ''}">
      <a class="brand" href="${home ? '#top' : services && servicePage === 'automatyzacja' ? '/' + lang + '/' : esc(base)}">Mateusz Pachulski</a>
      ${!services ? portalNavigation(base, current, lang) : `<nav class="home-nav" aria-label="${lang === 'pl' ? 'Sekcje' : lang === 'nl' ? 'Navigatie' : 'Sections'}">
        <a class="button primary" href="#kontakt">${lang === 'nl' ? 'Contact' : 'Kontakt'}</a>
        <button class="button home-menu-trigger" type="button" popovertarget="home-menu" aria-label="Menu">
          <span class="home-menu-icon" aria-hidden="true"></span><span class="home-menu-label">Menu</span>
        </button>
        <ul class="home-menu" id="home-menu" popover>
          <li><a href="${servicePage === 'automatyzacja' ? '#main' : esc(base) + 'automatyzacja/'}"${servicePage === 'automatyzacja' ? ' aria-current="page"' : ''}>${lang === 'nl' ? 'App-check' : 'Przegląd aplikacji'}</a></li>
          <li><a href="${servicePage === 'automatyzacja' ? '' : esc(base) + 'automatyzacja/'}#przyklad">${lang === 'nl' ? 'Voorbeeld van een boeking' : 'Przykład z rezerwacją'}</a></li>
          <li><a href="${servicePage === 'automatyzacja' ? '' : esc(base) + 'automatyzacja/'}#zakres">${lang === 'nl' ? 'Werkwijze en prijs' : 'Zakres i cena'}</a></li>
${brandLink ? `
          <li><a href="${esc(base)}automatyzacja/marka/"${servicePage === 'marka' ? ' aria-current="page"' : ''}>Marka i strona www</a></li>` : ''}
          <li>${servicePage === 'automatyzacja' ? `<a href="/${lang}/#work">Portfolio</a>` : `<a href="${esc(base)}#work">Portfolio (EN)</a>`}</li>
          <li><a href="${esc(base)}course/">${lang === 'nl' ? 'Technische cursussen (EN)' : 'Kursy techniczne (EN)'}</a></li>
        </ul>
      </nav>`}${home || (services && servicePage === 'automatyzacja') ? '\n      ' + languageLinks(lang, services) : ''}
    </div>
  </header>`,
  },
  action: {
    title: 'Action',
    use: 'Use primary for the main action in a section, secondary for a supporting action and text for a low-priority link.',
    variants: ['primary', 'secondary', 'text'],
    html: (variant, { text, href, submitValue }, attrs) => {
      const classes = variant === 'text' ? 'text-action' : `button${variant === 'primary' ? ' primary' : ''}`;
      if (href !== undefined && submitValue !== undefined) throw new Error('An action may have a destination or submit a form.');
      if (href !== undefined) return `<a class="${classes}" ${attrs} href="${esc(href)}">${esc(text)}</a>`;
      if (variant === 'text') throw new Error('Text actions require a link destination.');
      if (submitValue !== undefined) return `<button type="submit" class="${classes}" ${attrs} value="${esc(submitValue)}">${esc(text)}</button>`;
      return `<button type="button" class="${classes}" ${attrs}>${esc(text)}</button>`;
    },
  },
  'section-nav': {
    title: 'Section navigation',
    use: 'Use for jumps within one page. Give each destination one short label.',
    variants: ['links'],
    html: (_, { label, links }, attrs) => {
      if (new Set(links.map(link => link.href)).size !== links.length) throw new Error('Section navigation destinations must be unique.');
      return `<nav class="section-links" aria-label="${esc(label)}" ${attrs}>${links.map(link => `<a href="${esc(link.href)}">${esc(link.text)}</a>`).join(' ')}</nav>`;
    },
  },
  'course-card': {
    title: 'Course card',
    use: 'Start with the course title as the main link. Show the secondary continuation action when a learner has started.',
    variants: ['new', 'started'],
    html: (variant, { title, href, intro, contents, id, slugs, anchor, prerequisite, completed = 0, nextSlug = slugs[0] }, attrs) => {
      if (!href.endsWith('/') || !slugs.includes(nextSlug)) throw new Error('A course card needs a course directory and a valid puzzle destination.');
      const hidden = variant === 'new' ? ' hidden' : '';
      return `<li class="course-card"${anchor ? ` id="${esc(anchor)}"` : ''} ${attrs}${id ? ` data-progress="${esc(id)}" data-total="${slugs.length}"` : ''}>
        <h3><a href="${esc(href)}">${esc(title)}</a></h3>
        <p>${esc(intro)}</p>${prerequisite ? `\n        <p class="small">Builds on <a href="${esc(prerequisite.href)}">${esc(prerequisite.title)}</a></p>` : ''}
        <p class="small card-status"><span>${esc(contents)}</span><span class="mine"${hidden}>${completed}/${slugs.length} puzzles passed</span></p>
        <progress class="card-progress" value="${completed}" max="${slugs.length}" aria-label="${esc(title)} progress"${hidden}></progress>
        <a class="text-action" href="${esc(href + nextSlug)}.html" aria-label="Continue learning: ${esc(title)}" data-puzzles="${esc(slugs.join(' '))}"${hidden}>Continue learning</a>
      </li>`;
    },
  },
  disclosure: {
    title: 'Disclosure',
    use: 'Keep supporting information collapsible. Use module for a course outline entry and plain for supporting notes.',
    variants: ['plain', 'module'],
    html: (variant, { labelHtml, bodyHtml, open = false }, attrs) => `<details class="${variant === 'module' ? 'course-module' : 'course-extras'}" ${attrs}${open ? ' open' : ''}><summary>${labelHtml}</summary>${bodyHtml}</details>`,
  },
  'feature-panel': {
    title: 'Feature panel',
    use: 'Use for an optional demonstration or group of course paths. Keep it secondary to the main page task.',
    variants: ['dark'],
    html: (_, { title, titleId, bodyHtml }, attrs) => `<section class="feature-panel" aria-labelledby="${esc(titleId)}" ${attrs}><h2 id="${esc(titleId)}">${esc(title)}</h2>${bodyHtml}</section>`,
  },
  'search-field': {
    title: 'Search field',
    use: 'Give a search input a visible label. Put examples in the placeholder and keep search results next to the field.',
    variants: ['search'],
    html: (_, { id, label, placeholder, maxLength }, attrs) => `<div class="search-field" ${attrs}><label for="${esc(id)}">${esc(label)}</label><input id="${esc(id)}" type="search"${placeholder ? ` placeholder="${esc(placeholder)}"` : ''}${Number.isInteger(maxLength) && maxLength > 0 ? ` maxlength="${maxLength}" autocomplete="off"` : ''}></div>`,
  },
  status: {
    title: 'Status',
    use: 'Use one persistent live region for an operation. State what happened in words for pending, success and error.',
    variants: ['idle', 'pending', 'success', 'error'],
    html: (_, { text = '', id }, attrs) => `<p class="operation-status" ${attrs}${id ? ` id="${esc(id)}"` : ''} role="status" aria-atomic="true">${esc(text)}</p>`,
  },
};

function render(name, variant, fields) {
  const component = Object.hasOwn(components, name) && components[name];
  if (!component || !component.variants.includes(variant)) throw new Error(`Unknown design component or variant: ${name}/${variant}`);
  return component.html(variant, fields, `data-ui="${name}" data-variant="${variant}"`);
}

function guide(catalogSample) {
  const examples = {
    'site-header': 'Resize the page to see the compact menu. Open it and press Escape.',
    action: `<div class="actions">${render('action', 'primary', { text: 'Browse courses', href: '../course/' })} ${render('action', 'secondary', { text: 'Your learning', href: '../course/me' })} ${render('action', 'text', { text: 'Open the reservation lab', href: '../labs/parking-design/#race' })}</div>`,
    'section-nav': render('section-nav', 'links', { label: 'Example sections', links: [{ text: 'Course card', href: '#course-card' }, { text: 'Status', href: '#status' }] }),
    'course-card': `<ul class="courses">${render('course-card', 'new', catalogSample)}${render('course-card', 'started', { ...catalogSample, completed: 1, nextSlug: catalogSample.slugs[1] })}</ul>`,
    disclosure: `${render('disclosure', 'plain', { labelHtml: 'How the exercise works', bodyHtml: '<p>Each run starts with a fresh practice database.</p>' })}${render('disclosure', 'module', { labelHtml: '<span class="module-title">Bookings and lost replies</span>', bodyHtml: '<div class="module-body"><a href="../course/system-design/00-promise.html">Who gets the last space?</a></div>' })}`,
    'feature-panel': render('feature-panel', 'dark', { title: 'Two requests. One space.', titleId: 'example-reservation', bodyHtml: `<p>Compare the phone replies and check which booking was saved.</p>${render('action', 'text', { text: 'Open the reservation lab', href: '../labs/parking-design/#race' })}` }),
    'search-field': render('search-field', 'search', { id: 'example-search', label: 'Find a lesson', placeholder: 'Try TLS, Flow or state' }),
    status: `<p>Idle has no visible text. The region stays ready to announce the next update.</p>${render('status', 'idle', {})}${render('status', 'pending', { text: 'Running both requests…' })}${render('status', 'success', { text: 'Saved booking: Ada.' })}${render('status', 'error', { text: 'The browser database could not run. Open the worked exercise.' })}`,
  };
  return `<article class="wrap design-guide" aria-labelledby="guide-title">
    <h1 id="guide-title">Design system</h1>
    <p class="lede">Reusable components for pachulski.dev. Choose only the variants listed here.</p>
    ${render('section-nav', 'links', { label: 'Components', links: Object.entries(components).map(([name, component]) => ({ text: component.title, href: `#${name}` })) })}
    ${Object.entries(components).map(([name, component]) => `<section id="${name}" class="guide-component" aria-labelledby="${name}-heading">
      <h2 id="${name}-heading">${component.title}</h2><p>${component.use}</p>
      <div class="guide-example">${examples[name]}</div>
      <p class="small">Variants: ${component.variants.map(variant => `<code>${variant}</code>`).join(' ')}</p>
    </section>`).join('\n')}
  </article>`;
}

module.exports = { components, render, guide };
