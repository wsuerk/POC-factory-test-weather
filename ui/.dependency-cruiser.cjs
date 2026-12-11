// Architecture rules for the web page, checked by dependency-cruiser (.factory-manager/scripts/architecture.sh).
/** @type {import('dependency-cruiser').IConfiguration} */
module.exports = {
  forbidden: [
    {
      name: 'no-circular',
      severity: 'error',
      comment: 'Modules must not depend on each other in a cycle.',
      from: {},
      to: { circular: true },
    },
    {
      name: 'no-test-code-in-app',
      severity: 'error',
      comment: 'Application code must not import spec files or test-only packages.',
      from: { path: '^src/', pathNot: '\\.spec\\.ts$' },
      to: { path: ['\\.spec\\.ts$', '^node_modules/(jest|jest-preset-angular|@types/jest)/'] },
    },
    {
      name: 'no-orphans',
      severity: 'error',
      comment: 'Every module must be used (entry points and type declarations excepted).',
      from: { orphan: true, pathNot: ['\\.d\\.ts$', '^src/main\\.ts$', '\\.spec\\.ts$'] },
      to: {},
    },
    {
      name: 'not-to-unresolvable',
      severity: 'error',
      comment: 'Every import must resolve.',
      from: {},
      to: { couldNotResolve: true },
    },
  ],
  options: {
    doNotFollow: { path: 'node_modules' },
    tsPreCompilationDeps: true,
    tsConfig: { fileName: 'tsconfig.app.json' },
    enhancedResolveOptions: {
      exportsFields: ['exports'],
      conditionNames: ['import', 'require', 'node', 'default', 'types'],
      mainFields: ['module', 'main', 'types', 'typings'],
    },
  },
};
