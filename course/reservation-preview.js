'use strict';

const form = document.querySelector('[data-reservation-demo]');
const output = document.getElementById('reservation-result');
const buttons = [...form.querySelectorAll('button')];
let running = false;

form.hidden = false;
form.addEventListener('submit', async event => {
  event.preventDefault();
  if (running) return;
  running = true;
  const config = new FormData(form);
  config.set('first', event.submitter?.value ?? 'Ada');
  buttons.forEach(button => { button.setAttribute('aria-disabled', 'true'); });
  output.dataset.variant = 'pending';
  output.textContent = 'Running both requests…';
  try {
    const { replies, free, claims } = await window.parkingReservations.runParking(config);
    const committed = `Saved booking: ${claims[0]} · ${free} spaces free`;
    output.dataset.variant = 'success';
    output.textContent = [...replies, committed].join('\n');
  } catch {
    output.dataset.variant = 'error';
    output.textContent = 'This browser could not run the local database. You can still read the worked example in the lab.';
  } finally {
    running = false;
    buttons.forEach(button => { button.removeAttribute('aria-disabled'); });
  }
});
