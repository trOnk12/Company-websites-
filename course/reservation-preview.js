'use strict';

const form = document.querySelector('[data-reservation-demo]');
const output = form.nextElementSibling;
const buttons = [...form.querySelectorAll('button')];

form.hidden = false;
form.addEventListener('submit', async event => {
  event.preventDefault();
  const config = new FormData(form);
  config.set('first', event.submitter?.value ?? 'Ada');
  buttons.forEach(button => { button.disabled = true; });
  output.hidden = false;
  output.textContent = 'Running both requests…';
  try {
    const { replies, free, claims } = await window.parkingReservations.runParking(config);
    const committed = `Saved booking: ${claims[0]} · ${free} spaces free`;
    output.textContent = [...replies, committed].join('\n');
  } catch {
    output.textContent = 'This browser could not run the local database. You can still read the worked example in the lab.';
  } finally {
    buttons.forEach(button => { button.disabled = false; });
  }
});
