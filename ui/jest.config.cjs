// Jest runs the web page's unit tests (jest-preset-angular). JUnit reports are added on the command line by
// .factory-manager/scripts/build-and-test.sh only, so Stryker's runs don't write them.
const { createCjsPreset } = require('jest-preset-angular/presets');

/** @type {import('jest').Config} */
module.exports = {
  ...createCjsPreset({ tsconfig: '<rootDir>/tsconfig.spec.json' }),
  setupFilesAfterEnv: ['<rootDir>/setup-jest.ts'],
  roots: ['<rootDir>/src'],
  testMatch: ['**/*.spec.ts'],
};
