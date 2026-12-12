/** What the page sends to `GET /averages`: the fields exactly as the user entered them. */
export interface AveragesQuery {
  zip: string;
  days: string;
  units: string;
}

/** One measurement's average as the API returns it. `value` is null when `available` is false. */
export interface Average {
  value: number | null;
  unit: string;
  days: number;
  available: boolean;
}

/** The success body of `GET /averages`. */
export interface AveragesResult {
  startDate: string;
  endDate: string;
  days: number;
  units: string;
  averages: {
    temperature: Average;
    rainfall: Average;
    wind: Average;
    humidity: Average;
  };
  missingData: string | null;
  attribution: { text: string; url: string };
}

/** The fields the API can reject. */
export type AveragesField = 'zip' | 'days' | 'units';

/** The page's view of a failed request: messages next to fields, and one message above the form. */
export interface AveragesError {
  fields: Partial<Record<AveragesField, string>>;
  form: string | null;
}
