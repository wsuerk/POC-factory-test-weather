// Runs Stryker with the break threshold given on the command line: node stryker-run.mjs --thresholds.break <n>
// Stryker's own CLI has no threshold option, so this passes it to Stryker's API. The threshold is not hard-coded in
// stryker.config.mjs; .factory-manager/scripts/mutation.sh passes the factory's mutation minimum here.
import { Stryker } from '@stryker-mutator/core';

const args = process.argv.slice(2);
const flag = args.indexOf('--thresholds.break');
const value = flag >= 0 ? Number(args[flag + 1]) : Number.NaN;
if (!Number.isFinite(value)) {
  console.error('Usage: node stryker-run.mjs --thresholds.break <number>');
  process.exit(2);
}

try {
  // Stryker sets process.exitCode to 1 when the mutation score is under the break threshold.
  await new Stryker({ configFile: 'stryker.config.mjs', thresholds: { break: value } }).runMutationTest();
} catch (error) {
  console.error(error);
  process.exit(1);
}
