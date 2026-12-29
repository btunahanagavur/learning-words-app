package com.snapword.app.i18n

import com.snapword.app.domain.SensitiveText

fun AppStrings.label(kind: SensitiveText.Kind): String = when (kind) {
    SensitiveText.Kind.CARD -> sensitiveKindCard
    SensitiveText.Kind.IBAN -> sensitiveKindIban
    SensitiveText.Kind.NATIONAL_ID -> sensitiveKindNationalId
    SensitiveText.Kind.EMAIL -> sensitiveKindEmail
    SensitiveText.Kind.SECRET -> sensitiveKindSecret
    SensitiveText.Kind.PHONE -> sensitiveKindPhone
}

fun AppStrings.sensitiveWarningBodyFor(kind: SensitiveText.Kind): String =
    sensitiveWarningBody.replace("{kind}", label(kind))
