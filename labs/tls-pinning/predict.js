'use strict';

const scenarios = {
  original: { issuer: 'A', trusted: ['A'], name: 'checkout.test', key: 'A', pins: ['A'], detail: 'The existing certificate and key are unchanged.' },
  renewed: { issuer: 'A', trusted: ['A'], name: 'checkout.test', key: 'A', pins: ['A'], detail: 'A new certificate serial number, but the same key.' },
  old: { issuer: 'A', trusted: ['A'], name: 'checkout.test', key: 'B', pins: ['A'], detail: 'The server rotates to B; the installed app knows only A.' },
  backup: { issuer: 'A', trusted: ['A'], name: 'checkout.test', key: 'B', pins: ['A','B'], detail: 'The same rotated server; the app already knows the backup.' },
  normal: { issuer: 'B', trusted: ['A','B'], name: 'checkout.test', key: 'X', pins: null, detail: 'A different authorized credential from another trusted test root.' },
  pinned: { issuer: 'B', trusted: ['A','B'], name: 'checkout.test', key: 'X', pins: ['A','B'], detail: 'The same credential; the app also restricts public keys.' },
  name: { issuer: 'A', trusted: ['A'], name: 'other.test', key: 'A', pins: ['A'], detail: 'Correct key, but the certificate identifies the wrong service.' },
  chain: { issuer: 'B', trusted: ['A'], name: 'checkout.test', key: 'A', pins: ['A'], detail: 'Correct key and name, but the issuing root is not trusted.' },
};
const form = document.getElementById('prediction-form');
const scenario = document.getElementById('scenario');
const prediction = document.getElementById('prediction');
const desc = document.getElementById('scenario-description');
const result = document.getElementById('result');
function selectCase() {
  const c = scenarios[scenario.value];
  desc.textContent = c.detail + ' Issuer: Root ' + c.issuer +
    '. Trusted roots: ' + c.trusted.join(', ') + '. Certificate name: ' + c.name +
    '. Endpoint key: ' + c.key + '. Allowed pins: ' + (c.pins ? c.pins.join(', ') : 'no pin policy') + '.';
  prediction.value = '';
  result.textContent = '';
}
function classify(c) {
  if (!c.trusted.includes(c.issuer)) return ['chain-rejected','The issuing root is not trusted. TLS validation fails; the pin cannot establish trust. HTTP requests: 0.'];
  if (c.name !== 'checkout.test') return ['name-rejected','The certificate name differs from checkout.test. TLS validation fails before the additional pin check. HTTP requests: 0.'];
  if (c.pins && !c.pins.includes(c.key)) return ['pin-rejected','The TLS handshake succeeds, but the endpoint key is outside the allowed pin set. The client closes without sending HTTP. HTTP requests: 0.'];
  return ['accepted','Standard TLS validation succeeds and the optional pin policy is satisfied. HTTP requests: 1.'];
}
scenario.addEventListener('change',selectCase);
prediction.addEventListener('change',() => {result.textContent = '';});
form.addEventListener('submit',event => {
  event.preventDefault();
  const [expected, explanation] = classify(scenarios[scenario.value]);
  result.textContent = (prediction.value === expected ? 'Correct. ' : 'Not quite. ') + explanation;
});
selectCase();
document.getElementById('prediction-fallback').hidden = true;
document.getElementById('prediction-controls').hidden = false;
