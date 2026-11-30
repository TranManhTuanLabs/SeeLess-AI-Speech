package com.seeless.ai.speech.entitlement

/**
 * Product plan tiers. Production will eventually map Google Play products here.
 * DEV testing uses [DevTestEntitlementSource] only — not real billing.
 */
enum class EntitlementPlan {
    FREE,
    PLUS,
    PRO,
}

/**
 * Resolved entitlement seen by feature gates.
 * Source is abstract so Play Billing can replace DEV later without rewriting gates.
 */
data class EntitlementState(
    val plan: EntitlementPlan,
    val source: String,
)

/**
 * Abstraction for entitlement sources.
 * Today: DEV test prefs. Future: Google Play Billing → same interface.
 */
fun interface EntitlementSource {
    fun current(): EntitlementState
}

/**
 * DEV/TEST-only entitlement. Never network, never Play Billing.
 * When [enabled] is false, always FREE.
 */
class DevTestEntitlementSource(
    private val enabled: () -> Boolean,
    private val testPlan: () -> EntitlementPlan,
) : EntitlementSource {
    override fun current(): EntitlementState {
        if (!enabled()) {
            return EntitlementState(EntitlementPlan.FREE, source = "dev_off")
        }
        return EntitlementState(testPlan(), source = "dev_test")
    }
}

/**
 * Single entry for feature gates. UI/features call this, not prefs directly.
 */
class EntitlementResolver(
    private val source: EntitlementSource,
) {
    fun state(): EntitlementState = source.current()

    fun plan(): EntitlementPlan = state().plan

    fun isAtLeast(min: EntitlementPlan): Boolean {
        val order = listOf(EntitlementPlan.FREE, EntitlementPlan.PLUS, EntitlementPlan.PRO)
        return order.indexOf(plan()) >= order.indexOf(min)
    }

    fun hasPlusFeatures(): Boolean = isAtLeast(EntitlementPlan.PLUS)

    fun hasProFeatures(): Boolean = isAtLeast(EntitlementPlan.PRO)
}
