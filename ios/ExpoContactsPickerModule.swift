import Contacts
import ContactsUI
import ExpoModulesCore

struct PickOptions: Record {
  @Field var fields: [String] = ["phoneNumbers", "emails"]
  @Field var matchAllFields: Bool = false
  @Field var multiple: Bool = false
  @Field var limit: Int = 50
}

final class PickerBusyException: Exception {
  override var reason: String {
    "A contact picker is already open"
  }
}

final class NoViewControllerException: Exception {
  override var reason: String {
    "Could not find a view controller to present the contact picker from"
  }
}

public class ExpoContactsPickerModule: Module {
  // The picker holds its delegate weakly, so the module keeps it until the pick ends.
  private var activeDelegate: CNContactPickerDelegate?

  public func definition() -> ModuleDefinition {
    Name("ExpoContactsPicker")

    Function("getCapabilities") {
      return ["multipleSelection": true, "allFields": true]
    }

    AsyncFunction("pickContactsAsync") { (options: PickOptions, promise: Promise) in
      let fields = Set(options.fields)
      let limit = max(1, options.limit)
      let finish: ([CNContact]) -> Void = { [weak self] contacts in
        self?.activeDelegate = nil
        // iOS's picker has no selection limit, so keep the first `limit` contacts.
        promise.resolve(contacts.prefix(limit).map { ContactRecords.contact($0, fields: fields) })
      }
      let delegate: CNContactPickerDelegate = options.multiple
        ? MultipleContactsDelegate(completion: finish)
        : SingleContactDelegate(completion: finish)
      self.present(
        delegate: delegate,
        displayedKeys: ContactRecords.displayedKeys(fields: options.fields),
        enabling: ContactRecords.enablingPredicate(fields: options.fields, matchAll: options.matchAllFields),
        promise: promise
      )
    }.runOnQueue(.main)

    AsyncFunction("pickValueAsync") { (field: String, promise: Promise) in
      guard let entry = ContactRecords.fieldKeys[field], field == "phoneNumbers" || field == "emails" else {
        promise.reject("ERR_INVALID_FIELD", "pickValueAsync supports phoneNumbers and emails, got \(field)")
        return
      }
      let delegate = ContactPropertyDelegate { [weak self] property in
        self?.activeDelegate = nil
        promise.resolve(property.flatMap(ContactRecords.pickedValue))
      }
      self.present(
        delegate: delegate,
        displayedKeys: [entry.key],
        enabling: NSPredicate(format: entry.test),
        selectionOfProperty: NSPredicate(format: "key == %@", entry.key),
        promise: promise
      )
    }.runOnQueue(.main)
  }

  private func present(
    delegate: CNContactPickerDelegate,
    displayedKeys: [String],
    enabling: NSPredicate?,
    selectionOfProperty: NSPredicate? = nil,
    promise: Promise
  ) {
    guard activeDelegate == nil else {
      promise.reject(PickerBusyException())
      return
    }
    guard let presenter = appContext?.utilities?.currentViewController() else {
      promise.reject(NoViewControllerException())
      return
    }
    let picker = CNContactPickerViewController()
    picker.displayedPropertyKeys = displayedKeys
    picker.predicateForEnablingContact = enabling
    picker.predicateForSelectionOfProperty = selectionOfProperty
    picker.delegate = delegate
    activeDelegate = delegate
    presenter.present(picker, animated: true)
  }
}
