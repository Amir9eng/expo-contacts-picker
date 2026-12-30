import Contacts

/// Turns picked contacts into the plain records the JS side gets.
enum ContactRecords {
  /// The CNContact key and the NSPredicate test for each field JS can ask for.
  static let fieldKeys: [String: (key: String, test: String)] = [
    "phoneNumbers": (CNContactPhoneNumbersKey, "phoneNumbers.@count > 0"),
    "emails": (CNContactEmailAddressesKey, "emailAddresses.@count > 0"),
    "postalAddresses": (CNContactPostalAddressesKey, "postalAddresses.@count > 0"),
    "organization": (CNContactOrganizationNameKey, "organizationName != ''"),
    "birthday": (CNContactBirthdayKey, "birthday != nil"),
    "urls": (CNContactUrlAddressesKey, "urlAddresses.@count > 0")
  ]

  /// Contacts the user can pick: those with any (or every) requested field.
  static func enablingPredicate(fields: [String], matchAll: Bool) -> NSPredicate? {
    let tests = fields.compactMap { fieldKeys[$0]?.test }
    if tests.isEmpty {
      return nil
    }
    return NSPredicate(format: tests.joined(separator: matchAll ? " AND " : " OR "))
  }

  static func displayedKeys(fields: [String]) -> [String] {
    return fields.compactMap { fieldKeys[$0]?.key }
  }

  static func contact(_ contact: CNContact, fields: Set<String>) -> [String: Any] {
    return [
      "id": contact.identifier,
      "name": name(contact),
      "phoneNumbers": fields.contains("phoneNumbers") && contact.isKeyAvailable(CNContactPhoneNumbersKey)
        ? contact.phoneNumbers.map { labeled(label: $0.label, value: $0.value.stringValue) } : [],
      "emails": fields.contains("emails") && contact.isKeyAvailable(CNContactEmailAddressesKey)
        ? contact.emailAddresses.map { labeled(label: $0.label, value: $0.value as String) } : [],
      "postalAddresses": fields.contains("postalAddresses") && contact.isKeyAvailable(CNContactPostalAddressesKey)
        ? contact.postalAddresses.map { postalAddress($0) } : [],
      "organization": fields.contains("organization") ? organization(contact) : NSNull(),
      "birthday": fields.contains("birthday") ? birthday(contact) : NSNull(),
      "urls": fields.contains("urls") && contact.isKeyAvailable(CNContactUrlAddressesKey)
        ? contact.urlAddresses.map { labeled(label: $0.label, value: $0.value as String) } : []
    ]
  }

  /// One phone number or email the user picked with `pickValueAsync`.
  static func pickedValue(_ property: CNContactProperty) -> [String: Any]? {
    let value: String
    switch property.value {
    case let phone as CNPhoneNumber:
      value = phone.stringValue
    case let text as String:
      value = text
    default:
      return nil
    }
    var record = labeled(label: property.label, value: value)
    record["contactId"] = property.contact.identifier
    record["name"] = name(property.contact)
    return record
  }

  static func name(_ contact: CNContact) -> String {
    if let name = CNContactFormatter.string(from: contact, style: .fullName), !name.isEmpty {
      return name
    }
    if contact.isKeyAvailable(CNContactOrganizationNameKey) {
      return contact.organizationName
    }
    return ""
  }

  private static func labeled(label: String?, value: String) -> [String: Any] {
    let localized = label.map { CNLabeledValue<NSString>.localizedString(forLabel: $0) }
    return ["label": orNull(localized), "value": value]
  }

  private static func postalAddress(_ labeled: CNLabeledValue<CNPostalAddress>) -> [String: Any] {
    let address = labeled.value
    let localized = labeled.label.map { CNLabeledValue<NSString>.localizedString(forLabel: $0) }
    return [
      "label": orNull(localized),
      "street": nonEmpty(address.street),
      "city": nonEmpty(address.city),
      "region": nonEmpty(address.state),
      "postalCode": nonEmpty(address.postalCode),
      "country": nonEmpty(address.country),
      "formatted": CNPostalAddressFormatter.string(from: address, style: .mailingAddress)
    ]
  }

  private static func organization(_ contact: CNContact) -> Any {
    guard contact.isKeyAvailable(CNContactOrganizationNameKey) else {
      return NSNull()
    }
    let jobTitle = contact.isKeyAvailable(CNContactJobTitleKey) ? contact.jobTitle : ""
    if contact.organizationName.isEmpty && jobTitle.isEmpty {
      return NSNull()
    }
    return ["company": nonEmpty(contact.organizationName), "jobTitle": nonEmpty(jobTitle)]
  }

  private static func birthday(_ contact: CNContact) -> Any {
    guard contact.isKeyAvailable(CNContactBirthdayKey),
      let date = contact.birthday, let month = date.month, let day = date.day
    else {
      return NSNull()
    }
    let year = date.year.flatMap { $0 == NSDateComponentUndefined ? nil : $0 }
    return ["year": orNull(year), "month": month, "day": day]
  }

  private static func orNull<T>(_ value: T?) -> Any {
    return value.map { $0 as Any } ?? NSNull()
  }

  private static func nonEmpty(_ text: String) -> Any {
    return text.isEmpty ? NSNull() : text
  }
}
