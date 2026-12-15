package ae.network.nicardmanagementsdk.sample

import android.content.Context
import android.content.Intent

internal const val PERFORMANCE_SCHEME = "nicardbenchmark"
internal const val PERFORMANCE_HOST = "card-details"
internal const val PERFORMANCE_RESULT_ACTION =
    "ae.network.nicardmanagementsdk.PERFORMANCE_RESULT"
internal const val PERFORMANCE_RESULT_EXTRA = "status"

internal fun Context.publishPerformanceResult(result: String) {
    sendBroadcast(
        Intent(PERFORMANCE_RESULT_ACTION)
            .setPackage("ae.network.nicardmanagementsdk.benchmark")
            .putExtra(PERFORMANCE_RESULT_EXTRA, result)
    )
}
