# Changelog

## 0.1.0

First release.

- `pickContactsAsync()` and `pickContactAsync()`: the system contact picker with the fields you ask for (phone numbers, emails, postal addresses, organization, birthday, URLs). `CNContactPickerViewController` on iOS; the Android 17 contact picker, with multi-select and a selection limit, on Android 17 and later.
- `pickPhoneNumberAsync()` and `pickEmailAsync()`: pick one phone number or email address.
- `getCapabilities()`: whether the picker on this device can pick several contacts and return every field.
- No contacts permission on either platform. On Android 16 and earlier it falls back to the classic single-contact picker.
