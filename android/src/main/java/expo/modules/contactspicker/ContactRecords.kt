package expo.modules.contactspicker

import android.content.res.Resources
import android.database.Cursor
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Event
import android.provider.ContactsContract.CommonDataKinds.Organization
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import android.provider.ContactsContract.CommonDataKinds.Website

/** Turns ContactsContract.Data rows into the records the JS side gets. */
internal object ContactRecords {
  /** The Data MIME type for each field JS can ask for. */
  val fieldMimeTypes = mapOf(
    "phoneNumbers" to Phone.CONTENT_ITEM_TYPE,
    "emails" to Email.CONTENT_ITEM_TYPE,
    "postalAddresses" to StructuredPostal.CONTENT_ITEM_TYPE,
    "organization" to Organization.CONTENT_ITEM_TYPE,
    "birthday" to Event.CONTENT_ITEM_TYPE,
    "urls" to Website.CONTENT_ITEM_TYPE
  )

  // Columns of the Data table (and of the Android 17 picker's session rows).
  const val LOOKUP_KEY = "lookup"
  const val DISPLAY_NAME = "display_name"
  const val MIMETYPE = "mimetype"
  val dataProjection = arrayOf(LOOKUP_KEY, DISPLAY_NAME, MIMETYPE) + (1..10).map { "data$it" }

  /** A contact while its rows are read. */
  class Builder(val id: String, var name: String) {
    val phoneNumbers = mutableListOf<Map<String, Any?>>()
    val emails = mutableListOf<Map<String, Any?>>()
    val postalAddresses = mutableListOf<Map<String, Any?>>()
    val urls = mutableListOf<Map<String, Any?>>()
    var organization: Map<String, Any?>? = null
    var birthday: Map<String, Any?>? = null

    fun toMap(): Map<String, Any?> = mapOf(
      "id" to id,
      "name" to name,
      "phoneNumbers" to phoneNumbers,
      "emails" to emails,
      "postalAddresses" to postalAddresses,
      "organization" to organization,
      "birthday" to birthday,
      "urls" to urls
    )
  }

  /**
   * Groups the cursor's rows by contact, keeping only the requested fields.
   * Works for the Data table and the Contacts table (which only has the name).
   */
  fun contacts(cursor: Cursor, fields: Set<String>, resources: Resources): List<Map<String, Any?>> {
    val contacts = linkedMapOf<String, Builder>()
    while (cursor.moveToNext()) {
      val id = cursor.string(LOOKUP_KEY) ?: continue
      val contact = contacts.getOrPut(id) { Builder(id, cursor.string(DISPLAY_NAME) ?: "") }
      if (contact.name.isEmpty()) {
        contact.name = cursor.string(DISPLAY_NAME) ?: ""
      }
      addRow(contact, cursor, fields, resources)
    }
    return contacts.values.map { it.toMap() }
  }

  /** The first phone number or email in the cursor, for `pickValueAsync`. */
  fun pickedValue(cursor: Cursor, field: String, resources: Resources): Map<String, Any?>? {
    val contacts = contacts(cursor, setOf(field), resources)
    val contact = contacts.firstOrNull() ?: return null
    @Suppress("UNCHECKED_CAST")
    val value = (contact[field] as List<Map<String, Any?>>).firstOrNull() ?: return null
    return value + mapOf("contactId" to contact["id"], "name" to contact["name"])
  }

  private fun addRow(contact: Builder, cursor: Cursor, fields: Set<String>, resources: Resources) {
    val mimeType = cursor.string(MIMETYPE) ?: return
    val type = cursor.int("data2")
    val customLabel = cursor.string("data3")
    when (mimeType) {
      Phone.CONTENT_ITEM_TYPE -> if ("phoneNumbers" in fields) {
        val number = cursor.string("data1") ?: return
        val label = Phone.getTypeLabel(resources, type ?: customType(customLabel, Phone.TYPE_OTHER), customLabel)
        contact.phoneNumbers += labeled(label, number)
      }
      Email.CONTENT_ITEM_TYPE -> if ("emails" in fields) {
        val address = cursor.string("data1") ?: return
        val label = Email.getTypeLabel(resources, type ?: customType(customLabel, Email.TYPE_OTHER), customLabel)
        contact.emails += labeled(label, address)
      }
      StructuredPostal.CONTENT_ITEM_TYPE -> if ("postalAddresses" in fields) {
        val label = StructuredPostal.getTypeLabel(resources, type ?: customType(customLabel, StructuredPostal.TYPE_OTHER), customLabel)
        contact.postalAddresses += mapOf(
          "label" to label.toString().ifEmpty { null },
          "street" to cursor.string("data4"),
          "city" to cursor.string("data7"),
          "region" to cursor.string("data8"),
          "postalCode" to cursor.string("data9"),
          "country" to cursor.string("data10"),
          "formatted" to (cursor.string("data1") ?: "")
        )
      }
      Organization.CONTENT_ITEM_TYPE -> if ("organization" in fields && contact.organization == null) {
        val company = cursor.string("data1")
        val jobTitle = cursor.string("data4")
        if (company != null || jobTitle != null) {
          contact.organization = mapOf("company" to company, "jobTitle" to jobTitle)
        }
      }
      Event.CONTENT_ITEM_TYPE -> if ("birthday" in fields && type == Event.TYPE_BIRTHDAY) {
        contact.birthday = parseDate(cursor.string("data1"))
      }
      Website.CONTENT_ITEM_TYPE -> if ("urls" in fields) {
        val url = cursor.string("data1") ?: return
        contact.urls += mapOf("label" to customLabel, "value" to url)
      }
    }
  }

  // A row with a custom label but no type shows the label; with neither, "Other".
  private fun customType(customLabel: String?, other: Int): Int =
    if (customLabel != null) Phone.TYPE_CUSTOM else other

  private fun labeled(label: CharSequence?, value: String): Map<String, Any?> =
    mapOf("label" to label?.toString()?.ifEmpty { null }, "value" to value)

  /** Contacts stores birthdays as "yyyy-MM-dd", or "--MM-dd" without a year. */
  internal fun parseDate(text: String?): Map<String, Any?>? {
    val match = Regex("""^(\d{4}|-)-(\d{1,2})-(\d{1,2})""").find(text?.trim() ?: return null) ?: return null
    val (year, month, day) = match.destructured
    return mapOf(
      "year" to year.toIntOrNull(),
      "month" to month.toInt(),
      "day" to day.toInt()
    )
  }

  private fun Cursor.string(column: String): String? {
    val index = getColumnIndex(column)
    return if (index >= 0 && !isNull(index)) getString(index)?.ifEmpty { null } else null
  }

  private fun Cursor.int(column: String): Int? {
    val index = getColumnIndex(column)
    return if (index >= 0 && !isNull(index)) getString(index)?.toIntOrNull() else null
  }
}
