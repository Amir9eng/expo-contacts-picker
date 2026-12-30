import { NativeModule, registerWebModule, UnavailabilityError } from 'expo';

import type { Contact, ContactsPickerCapabilities, PickedValue } from './ExpoContactsPicker.types';

// Only Chrome on Android has a contact picker on the web (navigator.contacts), so the web
// module reports that nothing can be picked.
class ExpoContactsPickerModule extends NativeModule {
  getCapabilities(): ContactsPickerCapabilities {
    return { multipleSelection: false, allFields: false };
  }

  async pickContactsAsync(): Promise<Contact[]> {
    throw new UnavailabilityError('ExpoContactsPicker', 'pickContactsAsync');
  }

  async pickValueAsync(): Promise<PickedValue | null> {
    throw new UnavailabilityError('ExpoContactsPicker', 'pickValueAsync');
  }
}

export default registerWebModule(ExpoContactsPickerModule, 'ExpoContactsPicker');
