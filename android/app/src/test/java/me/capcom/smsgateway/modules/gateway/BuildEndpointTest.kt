package me.capcom.smsgateway.modules.gateway

import me.capcom.smsgateway.BuildConfig
import me.capcom.smsgateway.modules.settings.KeyValueStorage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.lang.reflect.Type

/**
 * The address a build talks to comes from the build, and only from the build.
 * It is written in android/gateway-endpoints.properties and baked in by
 * Gradle; these tests pin that no stored setting and no imported file can move
 * it, so an installed APK cannot be pointed at the wrong server.
 */
class BuildEndpointTest {

    private class MemoryStorage : KeyValueStorage {
        private val values = mutableMapOf<String, Any?>()

        override fun <T> set(key: String, value: T) {
            values[key] = value
        }

        @Suppress("UNCHECKED_CAST")
        override fun <T> get(key: String, typeOfT: Type): T? = values[key] as T?

        override fun remove(key: String) {
            values.remove(key)
        }
    }

    @Test
    fun theBuildDecidesTheAddress() {
        val settings = GatewaySettings(MemoryStorage())
        assertEquals(BuildConfig.GATEWAY_URL, settings.serverUrl)
        assertEquals(BuildConfig.GATEWAY_URL.isNotBlank(), settings.hasServerAddress)
    }

    @Test
    fun aStoredAddressCannotMoveTheBuild() {
        val storage = MemoryStorage()
        storage.set("cloud_url", "https://somewhere-else.example/mobile/v1")
        assertEquals(BuildConfig.GATEWAY_URL, GatewaySettings(storage).serverUrl)
    }

    @Test
    fun anImportedFileCannotMoveTheBuild() {
        val settings = GatewaySettings(MemoryStorage())
        settings.import(mapOf("cloud_url" to "https://somewhere-else.example/mobile/v1"))
        assertEquals(BuildConfig.GATEWAY_URL, settings.serverUrl)
    }

    @Test
    fun everyAddressIsHttpsOrAbsent() {
        listOf(BuildConfig.GATEWAY_URL, BuildConfig.WEBHOOK_URL).forEach { address ->
            if (address.isNotBlank()) {
                assertTrue("not https: $address", address.startsWith("https://"))
            }
        }
    }

    @Test
    fun theWebhookIsOurServerAndNotTheGateway() {
        // The webhook is our own server; the gateway is the transport that
        // carries the message there. A build that filled both with the same
        // address would register our function as the gateway.
        if (BuildConfig.WEBHOOK_URL.isNotBlank() && BuildConfig.GATEWAY_URL.isNotBlank()) {
            assertTrue(
                "the webhook and the gateway must not be the same address",
                BuildConfig.WEBHOOK_URL != BuildConfig.GATEWAY_URL
            )
        }
    }
}
