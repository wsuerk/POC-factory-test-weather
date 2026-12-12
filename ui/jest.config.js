// Unit tests: the *.spec.ts files next to the code under src/. The Playwright scenario tests in e2e/ never run here.
const { createCjsPreset } = require('jest-preset-angular/presets');

module.exports = {
  ...createCjsPreset(),
  setupFilesAfterEnv: ['<rootDir>/setup-jest.ts'],
  roots: ['<rootDir>/src'],
  // A regex, not a glob: globs skip dot folders, and Stryker runs Jest from its .stryker-tmp sandbox.
  testMatch: undefined,
  testRegex: '\\.spec\\.ts$',
};
