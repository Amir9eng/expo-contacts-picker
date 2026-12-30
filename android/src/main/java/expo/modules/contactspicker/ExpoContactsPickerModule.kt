package expo.modules.contactspicker

import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition

class ExpoContactsPickerModule : Module() {
  override fun definition() = ModuleDefinition {
    Name("ExpoContactsPicker")

    Function("hello") {
      "Hello world! 👋"
    }

    AsyncFunction("setValueAsync") { value: String ->
    }
  }
}
