// Runs Stryker with the break threshold given on the command line: node stryker-run.mjs --thresholds.break <0-100>.
// Stryker's own CLI has no flag for thresholds, and stryker.config.json holds none: the factory passes its mutation
// minimum (FM_MUTATION_MIN) from .factory-manager/scripts/mutation.sh. Exits non-zero below the threshold.
import { Stryker } from '@stryker-mutator/core';

const i = process.argv.indexOf('--thresholds.break');
const value = i >= 0 ? Number(process.argv[i + 1]) : NaN;
if (!Number.isFinite(value) || value < 0 || value > 100) {
  console.error('Usage: node stryker-run.mjs --thresholds.break <0-100>');
  process.exit(2);
}
const thresholds = { high: Math.max(80, value), low: Math.max(60, value), break: value };
await new Stryker({ configFile: 'stryker.config.json', thresholds }).runMutationTest();
