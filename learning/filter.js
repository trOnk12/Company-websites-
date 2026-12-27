'use strict';

(() => {
  const controls = document.getElementById('article-filters');
  const search = document.getElementById('article-search');
  const topic = document.getElementById('article-topic');
  const format = document.getElementById('article-format');
  const message = document.getElementById('article-status');
  const sections = document.querySelectorAll('.article-index > section');
  const tokens = text => text.toLowerCase().match(/[\p{L}\p{N}]+/gu) || [];
  const rows = Array.from(document.querySelectorAll('.article-index .log-entry'), row => ({
    row, words: tokens(row.textContent + ' ' + row.dataset.topics), topics: row.dataset.topics.split(' '),
  }));

  function filter() {
    const terms = tokens(search.value);
    let count = 0;
    for (const { row, topics, words } of rows) {
      row.hidden = (topic.value && !topics.includes(topic.value)) ||
        (format.value && row.dataset.format !== format.value) ||
        !terms.every(term => words.some(word => word === term || (term.length > 3 && word.startsWith(term))));
      if (!row.hidden) count++;
    }
    for (const section of sections) section.hidden = !section.querySelector('li:not([hidden])');
    message.textContent = count ? `${count} ${count === 1 ? 'result' : 'results'}` :
      'No matches. Try a different search or clear the filters.';
  }

  // Restore filtered results after reading an article, without putting search
  // terms in links, analytics or persistent storage.
  function remember() {
    filter();
    history.replaceState({ ...history.state, filters: [search.value, topic.value, format.value] }, '');
  }
  if (history.state?.filters) [search.value, topic.value, format.value] = history.state.filters;
  controls.addEventListener('input', remember);
  controls.querySelector('button').addEventListener('click', () => {
    search.value = topic.value = format.value = '';
    remember();
    search.focus();
  });
  controls.hidden = false;
  filter();
  window.addEventListener('pageshow', filter);
})();
