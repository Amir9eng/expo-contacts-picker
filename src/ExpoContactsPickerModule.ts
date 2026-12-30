import { NativeModule, requireNativeModule } from 'expo';

declare class ExpoContactsPickerModule extends NativeModule<{}> {
  hello(): string;
  setValueAsync(value: string): Promise<void>;
}

export default requireNativeModule<ExpoContactsPickerModule>('ExpoContactsPicker');
