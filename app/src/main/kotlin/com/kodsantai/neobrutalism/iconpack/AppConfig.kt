package com.kodsantai.neobrutalism.iconpack

/**
 * PLACEHOLDERS: set both values before release.
 *
 * While a value still points at example.com it counts as unset, and everything that needs it is hidden:
 * contact, problem reports and icon requests for the email, the privacy policy row for the URL.
 */
private const val SUPPORT_EMAIL = "support@example.com"
private const val PRIVACY_POLICY_URL = "https://example.com/privacy"

class AppConfig(supportEmail: String = SUPPORT_EMAIL, privacyPolicyUrl: String = PRIVACY_POLICY_URL) {
    val supportEmail = supportEmail.takeIf(::isSet)
    val privacyPolicyUrl = privacyPolicyUrl.takeIf(::isSet)

    private fun isSet(value: String) = value.isNotBlank() && "example.com" !in value
}
