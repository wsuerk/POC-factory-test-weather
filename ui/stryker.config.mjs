// @ts-check
// The break threshold is not set here: .factory-manager/scripts/mutation.sh passes the factory's mutation minimum on
// the command line (node stryker-run.mjs --thresholds.break "$FM_MUTATION_MIN").

/** @type {import('@stryker-mutator/api/core').PartialStrykerOptions} */
const config = {
  packageManager: 'npm',
  testRunner: 'command',
  commandRunner: {
    command: 'npx ng test --watch=false',
  },
  mutate: ['src/app/**/*.ts', '!src/app/**/*.spec.ts', '!src/app/app.config.ts'],
  reporters: ['clear-text', 'progress', 'html'],
  htmlReporter: { fileName: 'reports/mutation/mutation.html' },
};

export default config;
