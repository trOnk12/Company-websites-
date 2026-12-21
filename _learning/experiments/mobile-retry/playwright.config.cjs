module.exports = {
  testMatch: 'trips.spec.cjs',
  workers: 1,
  retries: 0,
  use: { trace: { mode: 'on', sources: false, screenshots: false, snapshots: true } },
};
