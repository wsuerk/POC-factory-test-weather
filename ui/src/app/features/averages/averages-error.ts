import { HttpErrorResponse } from '@angular/common/http';
import { AveragesError, AveragesField } from './averages.model';

export const UNREACHABLE_MESSAGE =
  "The averages service can't be reached right now. Please try again in a few minutes.";

const FIELDS: readonly string[] = ['zip', 'days', 'units'] satisfies AveragesField[];

interface Problem {
  detail?: unknown;
  errors?: unknown;
}

/**
 * Turns a failed averages request into what the page shows. Field problems go next to their fields; any other
 * problem the API explains goes above the form; anything the API didn't explain (no answer, a timeout, a body with no
 * `detail`) means the service can't be reached.
 */
export function toAveragesError(error: unknown): AveragesError {
  const problem = problemOf(error);
  const fields: AveragesError['fields'] = {};
  const others: string[] = [];
  for (const [key, message] of Object.entries(errorsOf(problem))) {
    if (FIELDS.includes(key)) {
      fields[key as AveragesField] = message;
    } else {
      others.push(message);
    }
  }
  const detail = typeof problem.detail === 'string' ? problem.detail : null;
  if (others.length > 0) {
    return { fields, form: others.join(' ') };
  }
  if (Object.keys(fields).length > 0) {
    return { fields, form: null };
  }
  return { fields, form: detail ?? UNREACHABLE_MESSAGE };
}

function problemOf(error: unknown): Problem {
  if (error instanceof HttpErrorResponse && typeof error.error === 'object' && error.error !== null) {
    return error.error as Problem;
  }
  return {};
}

function errorsOf(problem: Problem): Record<string, string> {
  if (typeof problem.errors !== 'object' || problem.errors === null) {
    return {};
  }
  return Object.fromEntries(
    Object.entries(problem.errors).filter((entry): entry is [string, string] => typeof entry[1] === 'string'),
  );
}
