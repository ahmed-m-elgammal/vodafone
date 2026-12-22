package me.capcom.smsgateway.modules.ping

import me.capcom.smsgateway.modules.settings.Exporter
import me.capcom.smsgateway.modules.settings.Importer
import me.capcom.smsgateway.modules.settings.KeyValueStorage
import me.capcom.smsgateway.modules.settings.get

class PingSettings(
    private val storage: KeyValueStorage,
) : Exporter, Importer {
    val enabled: Boolean
        get() = intervalSeconds != null

    /**
     * Seconds between check-ins, or null when the person turned it off by
     * setting zero.
     *
     * The check-in is what keeps the app alive and what bounds outbound delay
     * (docs/latency.md). The foreground service with its permanent notification
     * is the default, not an option to find in Settings: without it Android
     * freezes the app, and the send queue and the uploads stall until someone
     * opens the app. Five seconds is the interval the latency budget is written
     * against, and it stays a setting, so raising it trades outbound delay for
     * battery rather than needing a new build.
     */
    var intervalSeconds: Int?
        get() = (storage.get<Int>(INTERVAL_SECONDS) ?: DEFAULT_INTERVAL_SECONDS).takeIf { it > 0 }
        set(value) = storage.set(INTERVAL_SECONDS, value)

    companion object {
        private const val INTERVAL_SECONDS = "interval_seconds"

        const val DEFAULT_INTERVAL_SECONDS = 5
    }

    override fun export(): Map<String, *> {
        return mapOf(
            INTERVAL_SECONDS to intervalSeconds,
        )
    }

    override fun import(data: Map<String, *>): Boolean {
        return data.map { (key, value) ->
            when (key) {
                INTERVAL_SECONDS -> {
                    val newValue = value?.toString()?.toFloat()?.toInt()?.takeIf { it > 0 }
                    val changed = this.intervalSeconds != newValue

                    storage.set(
                        key,
                        newValue?.toString()
                    )

                    changed
                }

                else -> false
            }
        }.any { it }
    }
}