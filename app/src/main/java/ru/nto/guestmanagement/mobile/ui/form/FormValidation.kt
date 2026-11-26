package ru.nto.guestmanagement.mobile.ui.form

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.time.format.ResolverStyle
import ru.nto.guestmanagement.mobile.R
import ru.nto.guestmanagement.mobile.data.CreateRequestBody
import ru.nto.guestmanagement.mobile.data.toApi
import ru.nto.guestmanagement.mobile.ui.TestIds

enum class FormField(val apiKey: String?, val inputTag: String, val errorTag: String) {
    FULL_NAME("fullName", TestIds.FORM_FULL_NAME, TestIds.FORM_ERROR_FULL_NAME),
    PHONE("phone", TestIds.FORM_PHONE, TestIds.FORM_ERROR_PHONE),
    ORGANIZATION("organization", TestIds.FORM_ORGANIZATION, TestIds.FORM_ERROR_ORGANIZATION),
    PURPOSE("purpose", TestIds.FORM_PURPOSE, TestIds.FORM_ERROR_PURPOSE),
    DATE(null, TestIds.FORM_DATE, TestIds.FORM_ERROR_DATE),
    VALID_FROM("validFrom", TestIds.FORM_TIME_FROM, TestIds.FORM_ERROR_VALID_FROM),
    VALID_TO("validTo", TestIds.FORM_TIME_TO, TestIds.FORM_ERROR_VALID_TO);

    companion object {
        fun byApiKey(key: String): FormField? = entries.firstOrNull { it.apiKey == key }
    }
}

data class FormInput(
    val fullName: String = "",
    val phone: String = "",
    val organization: String = "",
    val purpose: String = "",
    val date: String = "",
    val timeFrom: String = "",
    val timeTo: String = "",
) {
    operator fun get(field: FormField): String = when (field) {
        FormField.FULL_NAME -> fullName
        FormField.PHONE -> phone
        FormField.ORGANIZATION -> organization
        FormField.PURPOSE -> purpose
        FormField.DATE -> date
        FormField.VALID_FROM -> timeFrom
        FormField.VALID_TO -> timeTo
    }

    fun with(field: FormField, value: String): FormInput = when (field) {
        FormField.FULL_NAME -> copy(fullName = value)
        FormField.PHONE -> copy(phone = value)
        FormField.ORGANIZATION -> copy(organization = value)
        FormField.PURPOSE -> copy(purpose = value)
        FormField.DATE -> copy(date = value)
        FormField.VALID_FROM -> copy(timeFrom = value)
        FormField.VALID_TO -> copy(timeTo = value)
    }
}

data class ValidationResult(
    val errors: Map<FormField, Int>,
    val body: CreateRequestBody?,
)

private val DATE_FORMAT = DateTimeFormatter.ofPattern("dd.MM.uuuu").withResolverStyle(ResolverStyle.STRICT)
private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm").withResolverStyle(ResolverStyle.STRICT)

private val DATE_SHAPE = Regex("[0-9]{2}\\.[0-9]{2}\\.[0-9]{4}")
private val TIME_SHAPE = Regex("[0-9]{2}:[0-9]{2}")
private val PHONE_SHAPE = Regex("\\+7[0-9]{10}")

fun parseFormDate(text: String): LocalDate? {
    if (!DATE_SHAPE.matches(text)) return null
    return try {
        LocalDate.parse(text, DATE_FORMAT)
    } catch (e: DateTimeParseException) {
        null
    }
}

fun parseFormTime(text: String): LocalTime? {
    if (!TIME_SHAPE.matches(text)) return null
    return try {
        LocalTime.parse(text, TIME_FORMAT)
    } catch (e: DateTimeParseException) {
        null
    }
}

fun validateForm(input: FormInput, now: LocalDateTime): ValidationResult {
    val errors = mutableMapOf<FormField, Int>()

    val fullName = input.fullName.trim()
    val phone = input.phone.trim()
    val organization = input.organization.trim()
    val purpose = input.purpose.trim()

    if (fullName.length !in 5..150) errors[FormField.FULL_NAME] = R.string.form_error_full_name
    if (!PHONE_SHAPE.matches(phone)) errors[FormField.PHONE] = R.string.form_error_phone
    if (organization.length > 150) errors[FormField.ORGANIZATION] = R.string.form_error_organization
    if (purpose.length !in 5..200) errors[FormField.PURPOSE] = R.string.form_error_purpose

    val date = parseFormDate(input.date.trim())
    val from = parseFormTime(input.timeFrom.trim())
    val to = parseFormTime(input.timeTo.trim())

    if (date == null) errors[FormField.DATE] = R.string.form_error_date
    if (from == null) errors[FormField.VALID_FROM] = R.string.form_error_time_from_format
    if (to == null) errors[FormField.VALID_TO] = R.string.form_error_time_to_format

    if (date != null && from != null && date.atTime(from).isBefore(now)) {
        errors[FormField.VALID_FROM] = R.string.form_error_time_from_past
    }
    if (from != null && to != null && !to.isAfter(from)) {
        errors[FormField.VALID_TO] = R.string.form_error_time_to_order
    }

    if (errors.isNotEmpty() || date == null || from == null || to == null) {
        return ValidationResult(errors, null)
    }
    return ValidationResult(
        errors = emptyMap(),
        body = CreateRequestBody(
            fullName = fullName,
            phone = phone,
            organization = organization.ifEmpty { null },
            purpose = purpose,
            validFrom = date.atTime(from).toApi(),
            validTo = date.atTime(to).toApi(),
        ),
    )
}
