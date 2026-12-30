import { registerWebModule, NativeModule } from 'expo';

// ExpoContactsPickerModule is not available on the web platform.
class ExpoContactsPickerModule extends NativeModule<{}> {}

export default registerWebModule(ExpoContactsPickerModule, 'ExpoContactsPickerModule');
