import ExpoModulesCore

public class ExpoContactsPickerModule: Module {
  public func definition() -> ModuleDefinition {
    Name("ExpoContactsPicker")

    Function("hello") {
      return "Hello world! 👋"
    }

    AsyncFunction("setValueAsync") { (value: String) in
    }
  }
}
