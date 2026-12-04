// Runs Stryker with the options in stryker.config.json. The Stryker CLI has no flag for the breaking threshold,
// so this entry point takes `--thresholds.break <score>` on the command line and passes it on.
import { Stryker } from '@stryker-mutator/core';

const args = process.argv.slice(2);
const at = args.indexOf('--thresholds.break');
const options = {};
if (at !== -1) {
  const score = Number(args[at + 1]);
  if (!Number.isFinite(score) || score < 0 || score > 100) {
    console.error(`--thresholds.break needs a score from 0 to 100, not '${args[at + 1] ?? ''}'.`);
    process.exit(2);
  }
  options.thresholds = { high: Math.max(score, 80), low: score, break: score };
}

try {
  await new Stryker(options).runMutationTest();
} catch (error) {
  console.error(error);
  process.exitCode = 1;
}
