// Mutation testing on the unit *.spec.ts files only (never e2e/). Stryker's CLI has no flag for the break threshold,
// so it comes from FM_MUTATION_MIN, which .factory-manager/scripts/mutation.sh passes in: nothing is hard-coded here.
const minimum = process.env.FM_MUTATION_MIN;
if (!minimum) {
  throw new Error('FM_MUTATION_MIN is required: run mutation testing through .factory-manager/scripts/mutation.sh');
}

/** @type {import('@stryker-mutator/api/core').PartialStrykerOptions} */
export default {
  testRunner: 'jest',
  jest: { configFile: 'jest.config.js' },
  mutate: ['src/**/*.ts', '!src/**/*.spec.ts', '!src/main.ts', '!src/app/app.config.ts'],
  coverageAnalysis: 'perTest',
  thresholds: { high: Number(minimum), low: Number(minimum), break: Number(minimum) },
  reporters: ['clear-text', 'progress', 'html'],
  htmlReporter: { fileName: 'reports/mutation/index.html' },
  tempDirName: '.stryker-tmp',
  ignorePatterns: ['dist', 'e2e', 'reports', 'test-results', 'playwright-report', '.angular'],
};
