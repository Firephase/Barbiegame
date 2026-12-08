package callfilter.app

import android.telecom.Call
import android.telecom.CallScreeningService
import callfilter.CallFilter
import callfilter.Decision
import java.time.LocalTime

/**
 * Система вызывает onScreenCall для каждого входящего звонка.
 * Для SILENCE телефон не звонит, но звонок виден как пропущенный; сам звонок не отклоняется.
 */
class ScreeningService : CallScreeningService() {
    override fun onScreenCall(callDetails: Call.Details) {
        if (callDetails.callDirection != Call.Details.DIRECTION_INCOMING) {
            respondToCall(callDetails, CallResponse.Builder().build())
            return
        }
        val number = callDetails.handle?.schemeSpecificPart
        val decision = CallFilter.decide(number, LocalTime.now(), SettingsStore(this).toEngineSettings())
        val response = CallResponse.Builder()
            .setSilenceCall(decision == Decision.SILENCE)
            .build()
        respondToCall(callDetails, response)
    }
}
