/** Contact data the picker can return. The contact's name is always included. */
export type ContactField =
  'phoneNumbers' | 'emails' | 'postalAddresses' | 'organization' | 'birthday' | 'urls';

export type PickContactsOptions = {
  /**
   * Which data to return, and which contacts can be picked: a contact needs at least one of
   * these fields (or all of them, with `matchAllFields`).
   * @default ['phoneNumbers', 'emails']
   */
  fields?: ContactField[];
  /**
   * Only contacts that have every field in `fields` can be picked.
   * @default false
   */
  matchAllFields?: boolean;
  /**
   * The most contacts `pickContactsAsync` returns. Android 17 shows the limit in the picker
   * (100 at most); iOS has no limit in its picker, so extra contacts are dropped.
   * @default 50
   */
  limit?: number;
};

/** A value with the label the user sees in Contacts, like "mobile" or "work". */
export type LabeledValue = {
  /** The label, localized. `null` when the value has none. */
  label: string | null;
  value: string;
};

export type PostalAddress = {
  label: string | null;
  street: string | null;
  city: string | null;
  region: string | null;
  postalCode: string | null;
  country: string | null;
  /** The whole address on one or more lines, ready to show. */
  formatted: string;
};

export type Birthday = {
  /** `null` when the user saved the birthday without a year. */
  year: number | null;
  /** 1–12. */
  month: number;
  day: number;
};

export type Contact = {
  /**
   * An identifier for the contact. Valid on this device only, and you can't read the contact
   * again with it, because the picker gives no lasting access.
   */
  id: string;
  /** The display name, as Contacts shows it. */
  name: string;
  /** Only the fields you asked for are filled in; the others stay empty. */
  phoneNumbers: LabeledValue[];
  emails: LabeledValue[];
  postalAddresses: PostalAddress[];
  organization: { company: string | null; jobTitle: string | null } | null;
  birthday: Birthday | null;
  urls: LabeledValue[];
};

/** One phone number or email address the user picked. */
export type PickedValue = LabeledValue & {
  contactId: string;
  /** The display name of the contact the value belongs to. */
  name: string;
};

export type ContactsPickerCapabilities = {
  /** `pickContactsAsync` can return more than one contact. */
  multipleSelection: boolean;
  /**
   * The picker returns every field you ask for. `false` on Android 16 and earlier, where only
   * the classic picker exists and a contact comes back with one phone number, email or address.
   */
  allFields: boolean;
};
