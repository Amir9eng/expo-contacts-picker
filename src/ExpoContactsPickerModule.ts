import { NativeModule, requireNativeModule } from 'expo';

import type {
  Contact,
  ContactField,
  ContactsPickerCapabilities,
  PickedValue,
} from './ExpoContactsPicker.types';

export type NativePickOptions = {
  fields: ContactField[];
  matchAllFields: boolean;
  multiple: boolean;
  limit: number;
};

declare class ExpoContactsPickerModule extends NativeModule {
  getCapabilities(): ContactsPickerCapabilities;
  pickContactsAsync(options: NativePickOptions): Promise<Contact[]>;
  pickValueAsync(field: 'phoneNumbers' | 'emails'): Promise<PickedValue | null>;
}

export default requireNativeModule<ExpoContactsPickerModule>('ExpoContactsPicker');
