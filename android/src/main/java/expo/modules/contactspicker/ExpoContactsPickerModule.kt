package expo.modules.contactspicker

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.provider.ContactsContract.CommonDataKinds.Email
import android.provider.ContactsContract.CommonDataKinds.Phone
import android.provider.ContactsContract.CommonDataKinds.StructuredPostal
import expo.modules.kotlin.Promise
import expo.modules.kotlin.exception.CodedException
import expo.modules.kotlin.exception.Exceptions
import expo.modules.kotlin.functions.Queues
import expo.modules.kotlin.modules.Module
import expo.modules.kotlin.modules.ModuleDefinition
import expo.modules.kotlin.records.Field
import expo.modules.kotlin.records.Record

class PickOptions : Record {
  @Field val fields: List<String> = listOf("phoneNumbers", "emails")
  @Field val matchAllFields: Boolean = false
  @Field val multiple: Boolean = false
  @Field val limit: Int = 50
}

class PickerBusyException : CodedException("A contact picker is already open")

class PickerUnavailableException(cause: Throwable) :
  CodedException("No app on this device can pick contacts", cause)

// The Android 17 (API 37) contact picker. Written out instead of using
// ContactsPickerSessionContract so the module still builds with compileSdk 36.
private const val ACTION_PICK_CONTACTS = "android.provider.action.PICK_CONTACTS"
private const val EXTRA_REQUESTED_DATA_FIELDS = "android.provider.extra.PICK_CONTACTS_REQUESTED_DATA_FIELDS"
private const val EXTRA_SELECTION_LIMIT = "android.provider.extra.PICK_CONTACTS_SELECTION_LIMIT"
private const val EXTRA_MATCH_ALL_DATA_FIELDS = "android.provider.extra.PICK_CONTACTS_MATCH_ALL_DATA_FIELDS"
// Without this, the system picker only shows its own UI for apps that target API 37; for
// others it forwards the intent to a contacts app, which may not handle it.
private const val EXTRA_USE_SYSTEM_CONTACTS_PICKER = "android.intent.extra.USE_SYSTEM_CONTACTS_PICKER"
private const val CONTACTS_PICKER_SDK = 37
private const val MAX_SELECTION = 100

private const val REQUEST_CODE = 0x6c70

class ExpoContactsPickerModule : Module() {
  /** The pick waiting for its activity result. */
  private class PendingPick(
    val promise: Promise,
    val fields: Set<String>,
    val limit: Int,
    /** Set for pickValueAsync: return the one picked value instead of contacts. */
    val valueField: String? = null
  )

  private var pending: PendingPick? = null

  private val hasContactsPicker: Boolean
    get() = Build.VERSION.SDK_INT >= CONTACTS_PICKER_SDK

  override fun definition() = ModuleDefinition {
    Name("ExpoContactsPicker")

    Function("getCapabilities") {
      mapOf("multipleSelection" to hasContactsPicker, "allFields" to hasContactsPicker)
    }

    AsyncFunction("pickContactsAsync") { options: PickOptions, promise: Promise ->
      val fields = options.fields.filter { it in ContactRecords.fieldMimeTypes }
      val limit = options.limit.coerceIn(1, MAX_SELECTION)
      val intent = if (hasContactsPicker) {
        contactsPickerIntent(fields, options.matchAllFields, options.multiple, limit)
      } else {
        legacyPickIntent(fields)
      }
      start(intent, PendingPick(promise, fields.toSet(), if (options.multiple) limit else 1), promise)
    }.runOnQueue(Queues.MAIN)

    AsyncFunction("pickValueAsync") { field: String, promise: Promise ->
      if (field != "phoneNumbers" && field != "emails") {
        promise.reject("ERR_INVALID_FIELD", "pickValueAsync supports phoneNumbers and emails, got $field", null)
        return@AsyncFunction
      }
      // With one requested field, the Android 17 picker lets the user pick a single value.
      val intent = if (hasContactsPicker) {
        contactsPickerIntent(listOf(field), matchAll = false, multiple = false, limit = 1)
      } else {
        legacyPickIntent(listOf(field))
      }
      start(intent, PendingPick(promise, setOf(field), 1, valueField = field), promise)
    }.runOnQueue(Queues.MAIN)

    OnActivityResult { _, payload ->
      if (payload.requestCode != REQUEST_CODE) {
        return@OnActivityResult
      }
      val pick = pending ?: return@OnActivityResult
      pending = null
      val uri = payload.data?.data
      if (payload.resultCode != Activity.RESULT_OK || uri == null) {
        pick.promise.resolve(if (pick.valueField != null) null else emptyList<Any>())
        return@OnActivityResult
      }
      try {
        pick.promise.resolve(read(uri, pick))
      } catch (e: Exception) {
        pick.promise.reject("ERR_READ_CONTACTS", "Could not read the picked contacts: ${e.message}", e)
      }
    }
  }

  private fun contactsPickerIntent(fields: List<String>, matchAll: Boolean, multiple: Boolean, limit: Int) =
    Intent(ACTION_PICK_CONTACTS).apply {
      putExtra(EXTRA_USE_SYSTEM_CONTACTS_PICKER, true)
      putStringArrayListExtra(
        EXTRA_REQUESTED_DATA_FIELDS,
        ArrayList(fields.mapNotNull { ContactRecords.fieldMimeTypes[it] })
      )
      putExtra(EXTRA_MATCH_ALL_DATA_FIELDS, matchAll)
      if (multiple) {
        putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true)
        putExtra(EXTRA_SELECTION_LIMIT, limit)
      }
    }

  /**
   * Android 16 and earlier: the classic picker returns one contact. Picking a phone number,
   * email or address row gives read access to that row without READ_CONTACTS; for other
   * fields, only the contact's name can be read.
   */
  private fun legacyPickIntent(fields: List<String>): Intent {
    val type = when {
      "phoneNumbers" in fields -> Phone.CONTENT_TYPE
      "emails" in fields -> Email.CONTENT_TYPE
      "postalAddresses" in fields -> StructuredPostal.CONTENT_TYPE
      else -> null
    }
    return Intent(Intent.ACTION_PICK).apply {
      if (type != null) {
        setType(type)
      } else {
        data = ContactsContract.Contacts.CONTENT_URI
      }
    }
  }

  private fun start(intent: Intent, pick: PendingPick, promise: Promise) {
    if (pending != null) {
      promise.reject(PickerBusyException())
      return
    }
    val activity = appContext.currentActivity ?: throw Exceptions.MissingActivity()
    pending = pick
    try {
      activity.startActivityForResult(intent, REQUEST_CODE)
    } catch (e: ActivityNotFoundException) {
      pending = null
      promise.reject(PickerUnavailableException(e))
    }
  }

  /** Reads the result now: the picker only grants access to it for a short time. */
  private fun read(uri: Uri, pick: PendingPick): Any? {
    val context = appContext.reactContext ?: throw Exceptions.ReactContextLost()
    val isContactRow = uri.toString().startsWith(ContactsContract.Contacts.CONTENT_URI.toString())
    val projection = if (isContactRow) {
      arrayOf(ContactRecords.LOOKUP_KEY, ContactRecords.DISPLAY_NAME)
    } else {
      ContactRecords.dataProjection
    }
    val cursor = context.contentResolver.query(uri, projection, null, null, null)
      ?: throw IllegalStateException("The contacts provider returned no rows")
    return cursor.use {
      if (pick.valueField != null) {
        ContactRecords.pickedValue(it, pick.valueField, context.resources)
      } else {
        ContactRecords.contacts(it, pick.fields, context.resources).take(pick.limit)
      }
    }
  }
}
