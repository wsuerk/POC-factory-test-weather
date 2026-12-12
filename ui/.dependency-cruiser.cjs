/**
 * Architecture rules for the web page (ADR 0003): features live under src/app/features/<feature>/ and don't import
 * each other; the shell (app.ts, app.config.ts, app.routes.ts) is layout and routing only.
 * @type {import('dependency-cruiser').IConfiguration}
 */
module.exports = {
  forbidden: [
    {
      name: 'features-do-not-import-each-other',
      comment: 'A feature uses only its own code; shared code goes outside features/.',
      severity: 'error',
      from: { path: '^src/app/features/([^/]+)/' },
      to: { path: '^src/app/features/([^/]+)/', pathNot: '^src/app/features/$1/' },
    },
    {
      name: 'shell-makes-no-http-calls',
      comment: 'The shell makes no HTTP calls: each feature has its own data-access service.',
      severity: 'error',
      from: { path: '^src/app/app(\\.routes)?\\.ts$' },
      // Resolved paths look like node_modules/@angular/common/types/http.d.ts or .../fesm2022/http.mjs.
      to: { path: ['@angular/common/http', '@angular/common/types/http', '@angular/common/fesm2022/http'] },
    },
    {
      name: 'shell-holds-no-feature-code',
      comment: 'Only the routes may point at a feature, and only at its page component.',
      severity: 'error',
      from: { path: '^src/app/app(\\.config)?\\.ts$' },
      to: { path: '^src/app/features/' },
    },
    {
      name: 'routes-load-only-feature-pages',
      comment: 'The routes load a feature page, never its services or models.',
      severity: 'error',
      from: { path: '^src/app/app\\.routes\\.ts$' },
      to: { path: '^src/app/features/', pathNot: '^src/app/features/[^/]+/[^/]+-page\\.ts$' },
    },
    {
      name: 'no-loose-code-in-the-shell-folder',
      comment: 'Code in src/app/ itself is the shell only; feature code goes under src/app/features/.',
      severity: 'error',
      from: {
        path: '^src/app/[^/]+\\.ts$',
        pathNot: '^src/app/app(\\.config|\\.routes)?(\\.spec)?\\.ts$',
      },
      to: {},
    },
    {
      name: 'no-circular',
      severity: 'error',
      from: {},
      to: { circular: true },
    },
    {
      name: 'not-to-unresolvable',
      severity: 'error',
      from: {},
      to: { couldNotResolve: true },
    },
  ],
  options: {
    doNotFollow: { path: 'node_modules' },
    exclude: { path: '\\.spec\\.ts$' },
    tsPreCompilationDeps: true,
    tsConfig: { fileName: 'tsconfig.app.json' },
    enhancedResolveOptions: {
      exportsFields: ['exports'],
      conditionNames: ['import', 'require', 'node', 'default', 'types'],
    },
  },
};
