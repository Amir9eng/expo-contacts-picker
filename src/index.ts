import type {
  Contact,
  ContactField,
  ContactsPickerCapabilities,
  PickContactsOptions,
  PickedValue,
} from './ExpoContactsPicker.types';
import ExpoContactsPickerModule, { type NativePickOptions } from './ExpoContactsPickerModule';

export * from './ExpoContactsPicker.types';

const DEFAULT_LIMIT = 50;
const MAX_LIMIT = 100;

function nativeOptions(options: PickContactsOptions, multiple: boolean): NativePickOptions {
  const fields: ContactField[] = options.fields?.length
    ? options.fields
    : ['phoneNumbers', 'emails'];
  const limit = Math.round(options.limit ?? DEFAULT_LIMIT);
  if (multiple && !(limit >= 1 && limit <= MAX_LIMIT)) {
    throw new RangeError(`limit must be between 1 and ${MAX_LIMIT}, got ${options.limit}`);
  }
  return {
    fields: [...new Set(fields)],
    matchAllFields: options.matchAllFields ?? false,
    multiple,
    limit: multiple ? limit : 1,
  };
}

/** What the system picker can do on this device. */
export function getCapabilities(): ContactsPickerCapabilities {
  return ExpoContactsPickerModule.getCapabilities();
}

/**
 * Opens the system contact picker and lets the user pick several contacts.
 * No contacts permission is needed. Resolves an empty array if the user cancels.
 *
 * On Android 16 and earlier the system picker picks one contact, so this resolves at most one;
 * check `getCapabilities().multipleSelection`.
 */
export async function pickContactsAsync(options: PickContactsOptions = {}): Promise<Contact[]> {
  return ExpoContactsPickerModule.pickContactsAsync(nativeOptions(options, true));
}

/**
 * Opens the system contact picker for one contact.
 * Resolves `null` if the user cancels.
 */
export async function pickContactAsync(
  options: Omit<PickContactsOptions, 'limit'> = {}
): Promise<Contact | null> {
  const contacts = await ExpoContactsPickerModule.pickContactsAsync(nativeOptions(options, false));
  return contacts[0] ?? null;
}

/**
 * Lets the user pick one phone number. Contacts without a phone number can't be picked, and a
 * contact with several numbers asks which one. Resolves `null` if the user cancels.
 */
export async function pickPhoneNumberAsync(): Promise<PickedValue | null> {
  return ExpoContactsPickerModule.pickValueAsync('phoneNumbers');
}

/** Like `pickPhoneNumberAsync`, for one email address. */
export async function pickEmailAsync(): Promise<PickedValue | null> {
  return ExpoContactsPickerModule.pickValueAsync('emails');
}
