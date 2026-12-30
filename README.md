# expo-contacts-picker

Let users pick contacts with the system contact picker, in Expo and React Native. **No contacts permission** on iOS or Android: the user chooses which contacts to share, and your app only gets those.

- **`pickContactsAsync()`**: pick several contacts, with the fields you ask for: phone numbers, emails, postal addresses, organization, birthday and URLs.
- **`pickContactAsync()`**: pick one contact.
- **`pickPhoneNumberAsync()`** and **`pickEmailAsync()`**: pick one phone number or email address. A contact with several numbers asks which one.
- iOS uses `CNContactPickerViewController`. Android 17 uses the new system contact picker; older Android versions use the classic picker.

<p align="center">
  <img src="https://raw.githubusercontent.com/Amir9eng/expo-contacts-picker/main/docs/ios-pick-contacts.png" alt="Example app on iOS showing three picked contacts with phone numbers, emails, addresses and birthdays" width="250">
  &nbsp;
  <img src="https://raw.githubusercontent.com/Amir9eng/expo-contacts-picker/main/docs/android-system-picker.png" alt="The Android 17 system contact picker listing four contacts" width="250">
  &nbsp;
  <img src="https://raw.githubusercontent.com/Amir9eng/expo-contacts-picker/main/docs/android-pick-contacts.png" alt="Example app on Android 17 showing three picked contacts" width="250">
  <br>
  <sub>The iOS 27 Simulator, and the Android 17 system picker and result. The contacts are sample data.</sub>
</p>

```tsx
import { pickContactsAsync, pickPhoneNumberAsync } from 'expo-contacts-picker';

// Invite friends: up to 5 contacts, with their phone numbers and emails.
const contacts = await pickContactsAsync({ fields: ['phoneNumbers', 'emails'], limit: 5 });
for (const contact of contacts) {
  console.log(contact.name, contact.phoneNumbers[0]?.value);
}

// Fill in a phone number field.
const picked = await pickPhoneNumberAsync();
if (picked) setPhone(picked.value);
```

## Installation

```bash
npx expo install expo-contacts-picker
npx expo run:ios     # or run:android
```

Bare React Native: install [`expo`](https://docs.expo.dev/bare/installing-expo-modules/) first, then `npx pod-install`.

No permissions, Info.plist keys or config plugin are needed.

## Platforms

|                            | Several contacts                                            | Fields returned                                                                                                    |
| -------------------------- | ----------------------------------------------------------- | ------------------------------------------------------------------------------------------------------------------ |
| **iOS**                    | Yes. No limit in the picker, so extra contacts are dropped. | All the fields you ask for                                                                                         |
| **Android 17+**            | Yes, up to 100. The picker shows the limit.                 | All the fields you ask for                                                                                         |
| **Android 16 and earlier** | No, one contact                                             | One phone number, email or address (the first of those in `fields`); with none of those in `fields`, only the name |

Check what the device can do with `getCapabilities()`.

On Android 17 the module sets `EXTRA_USE_SYSTEM_CONTACTS_PICKER`. Without it, Android only shows its own picker to apps that target API 37; for others it hands the request to a contacts app, and on an emulator with none that accepts it you get "No apps can perform this action".

## API

### `pickContactsAsync(options?): Promise<Contact[]>`

Opens the picker for several contacts. Resolves an empty array if the user cancels.

| Option           | Type             | Default                      |                                                                           |
| ---------------- | ---------------- | ---------------------------- | ------------------------------------------------------------------------- |
| `fields`         | `ContactField[]` | `['phoneNumbers', 'emails']` | Which data to return. Contacts with none of these fields can't be picked. |
| `matchAllFields` | `boolean`        | `false`                      | Only contacts that have every field in `fields` can be picked.            |
| `limit`          | `number`         | `50`                         | The most contacts to return, 1–100.                                       |

`ContactField` is one of `phoneNumbers`, `emails`, `postalAddresses`, `organization`, `birthday` or `urls`. The name is always returned.

```ts
type Contact = {
  id: string; // valid on this device only
  name: string;
  phoneNumbers: LabeledValue[]; // { label: 'mobile', value: '+1 555 0100' }
  emails: LabeledValue[];
  postalAddresses: PostalAddress[]; // street, city, region, postalCode, country, formatted
  organization: { company: string | null; jobTitle: string | null } | null;
  birthday: { year: number | null; month: number; day: number } | null;
  urls: LabeledValue[];
};
```

Only the fields you asked for are filled in. Labels are localized, as Contacts shows them ("mobile" on iOS, "Mobile" on Android).

### `pickContactAsync(options?): Promise<Contact | null>`

The same for one contact. Resolves `null` if the user cancels.

### `pickPhoneNumberAsync(): Promise<PickedValue | null>` and `pickEmailAsync()`

The user picks one value; contacts without one can't be picked.

```ts
type PickedValue = { contactId: string; name: string; label: string | null; value: string };
```

### `getCapabilities(): ContactsPickerCapabilities`

```ts
type ContactsPickerCapabilities = { multipleSelection: boolean; allFields: boolean };
```

`true` for both on iOS and Android 17+, `false` for both on Android 16 and earlier.

### Errors

- Only one picker can be open at a time; a second call rejects.
- On the web the functions throw `UnavailabilityError`.

## Privacy

The picker gives your app the picked contacts once, not ongoing access. The `id` can't be used to read the contact again. On Android the module reads the result as soon as the picker closes, because the access ends soon after. Save what you need.

## Example app

```bash
git clone https://github.com/Amir9eng/expo-contacts-picker && cd expo-contacts-picker
npm install && cd example && npm install
npx expo run:ios     # or run:android
```

Switch fields on and off, then try each kind of pick.

## Tested

- **iOS 27.3 Simulator (iPhone 17):** several contacts, one contact with addresses and birthday, and one phone number, with Apple's sample contacts.
- **Android 17 emulator (API 37):** the system picker for several contacts (limit 3), one contact with every field, one phone number, and cancelling.
- **Android 16 emulator (API 36):** the fallback through Google Contacts for one contact and one phone number.
- Not yet tested on real devices.

## License

MIT
