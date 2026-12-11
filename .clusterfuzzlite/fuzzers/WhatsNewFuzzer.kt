import app.tend.model.whatsNew
import com.code_intelligence.jazzer.api.FuzzedDataProvider

/** About reads the bundled CHANGELOG; no changelog text may crash it. */
object WhatsNewFuzzer {
    @JvmStatic
    fun fuzzerTestOneInput(data: FuzzedDataProvider) {
        val version = data.consumeString(20)
        whatsNew(data.consumeRemainingAsString(), version)
    }
}
