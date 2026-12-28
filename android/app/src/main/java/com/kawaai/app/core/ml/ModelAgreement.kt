package com.kawaai.app.core.ml

/**
 * Combines the phone model and the server model.
 *
 * The two models use different names: the phone model says "cerscospora" and "leaf_rust",
 * the server says "cercospora" and "coffee_leaf_rust". The server also has "leaf_miner",
 * which the app has no disease information for.
 *
 * Rule: if both agree, show that disease. If they disagree, show the answer of the model
 * that is more sure. If the more-sure answer is Leaf Miner (not in the app), show the phone
 * model's answer marked as inconclusive, so the farmer is asked to check again.
 */
object ModelAgreement {

    data class Decision(
        val displayClass: String,   // app class name, e.g. "cerscospora"
        val confidence: Float,
        val agreed: Boolean,
        val inconclusive: Boolean,
    )

    private val phoneToCanonical = mapOf(
        "cerscospora" to "cercospora",
        "healthy" to "healthy",
        "leaf_rust" to "leaf_rust",
        "phoma" to "phoma",
    )
    private val serverToCanonical = mapOf(
        "cercospora" to "cercospora",
        "healthy" to "healthy",
        "coffee_leaf_rust" to "leaf_rust",
        "phoma" to "phoma",
        "leaf_miner" to "leaf_miner",
    )
    private val canonicalToApp = mapOf(
        "cercospora" to "cerscospora",
        "healthy" to "healthy",
        "leaf_rust" to "leaf_rust",
        "phoma" to "phoma",
    )

    fun decide(phoneClass: String, phoneConfidence: Float, serverClass: String, serverConfidence: Float): Decision {
        val phone = phoneToCanonical[phoneClass.lowercase()]
            ?: return Decision(phoneClass, phoneConfidence, agreed = false, inconclusive = true)
        val server = serverToCanonical[serverClass.lowercase()]
            ?: return Decision(phoneClass, phoneConfidence, agreed = false, inconclusive = true)

        if (phone == server) {
            return Decision(canonicalToApp.getValue(phone), maxOf(phoneConfidence, serverConfidence), agreed = true, inconclusive = false)
        }
        if (serverConfidence > phoneConfidence) {
            val appClass = canonicalToApp[server]
                ?: return Decision(phoneClass, phoneConfidence, agreed = false, inconclusive = true)
            return Decision(appClass, serverConfidence, agreed = false, inconclusive = false)
        }
        return Decision(phoneClass, phoneConfidence, agreed = false, inconclusive = false)
    }
}
