import ContactsUI

// CNContactPickerViewController picks by which delegate methods exist: implementing
// didSelect contacts turns on multi-select, and didSelect contactProperty picks one value.
// So each kind of pick gets its own delegate class.

/// Picks one contact.
final class SingleContactDelegate: NSObject, CNContactPickerDelegate {
  private let completion: ([CNContact]) -> Void

  init(completion: @escaping ([CNContact]) -> Void) {
    self.completion = completion
  }

  func contactPicker(_ picker: CNContactPickerViewController, didSelect contact: CNContact) {
    completion([contact])
  }

  func contactPickerDidCancel(_ picker: CNContactPickerViewController) {
    completion([])
  }
}

/// Picks several contacts.
final class MultipleContactsDelegate: NSObject, CNContactPickerDelegate {
  private let completion: ([CNContact]) -> Void

  init(completion: @escaping ([CNContact]) -> Void) {
    self.completion = completion
  }

  func contactPicker(_ picker: CNContactPickerViewController, didSelect contacts: [CNContact]) {
    completion(contacts)
  }

  func contactPickerDidCancel(_ picker: CNContactPickerViewController) {
    completion([])
  }
}

/// Picks one phone number or email address.
final class ContactPropertyDelegate: NSObject, CNContactPickerDelegate {
  private let completion: (CNContactProperty?) -> Void

  init(completion: @escaping (CNContactProperty?) -> Void) {
    self.completion = completion
  }

  func contactPicker(_ picker: CNContactPickerViewController, didSelect contactProperty: CNContactProperty) {
    completion(contactProperty)
  }

  func contactPickerDidCancel(_ picker: CNContactPickerViewController) {
    completion(nil)
  }
}
