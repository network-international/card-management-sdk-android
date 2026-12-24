package ae.network.nicardmanagementsdk.benchmark

import android.os.Trace
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import androidx.benchmark.macro.ExperimentalMetricApi
import androidx.benchmark.macro.StartupMode
import androidx.benchmark.macro.StartupTimingMetric
import androidx.benchmark.macro.TraceSectionMetric
import androidx.benchmark.macro.junit4.MacrobenchmarkRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
@OptIn(ExperimentalMetricApi::class)
class CardDetailsBenchmark {
    @get:Rule
    val benchmarkRule = MacrobenchmarkRule()

    private val configuration: PerformanceConfiguration by lazy {
        val path = InstrumentationRegistry.getArguments().getString(CONFIG_PATH_ARGUMENT)
        require(!path.isNullOrBlank()) { "Missing $CONFIG_PATH_ARGUMENT instrumentation argument" }
        PerformanceConfiguration(
            configPath = path,
            coldIterations = InstrumentationRegistry.getArguments()
                .getString(COLD_ITERATIONS_ARGUMENT)?.toIntOrNull() ?: 3,
            warmIterations = InstrumentationRegistry.getArguments()
                .getString(WARM_ITERATIONS_ARGUMENT)?.toIntOrNull() ?: 5,
        )
    }

    @Test
    fun coldLaunchAndViewCardDetails() {
        runStartupScenario(StartupMode.COLD, configuration.coldIterations)
    }

    @Test
    fun warmLaunchAndViewCardDetails() {
        runStartupScenario(StartupMode.WARM, configuration.warmIterations)
    }

    @Test
    fun hotSubsequentViewCardDetails() {
        runStartupScenario(StartupMode.HOT, configuration.warmIterations)
    }

    private fun runStartupScenario(startupMode: StartupMode, iterations: Int) {
        benchmarkRule.measureRepeated(
            packageName = TARGET_PACKAGE,
            metrics = listOf(
                StartupTimingMetric(),
                TraceSectionMetric(CARD_DETAILS_TRACE_SECTION, targetPackageOnly = false),
                TraceSectionMetric(REQUEST_LIFECYCLE_TRACE_SECTION, targetPackageOnly = false),
            ),
            iterations = iterations,
            startupMode = startupMode,
            setupBlock = {
                pressHome()
            },
        ) {
            val result = AtomicReference("timeout")
            val latch = CountDownLatch(1)
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context?, intent: Intent?) {
                    if (intent?.action == PERFORMANCE_RESULT_ACTION) {
                        val status = intent.getStringExtra(PERFORMANCE_RESULT_EXTRA) ?: return
                        if (status != "pending") {
                            result.set(status)
                            latch.countDown()
                        }
                    }
                }
            }
            val receiverContext = registerResultReceiver(receiver)
            Trace.beginAsyncSection(CARD_DETAILS_TRACE_SECTION, TRACE_TOKEN)
            try {
                executeShellCommand(
                    "am start -W -a android.intent.action.VIEW " +
                        "-d $PERFORMANCE_DEEP_LINK"
                )
                check(latch.await(OPERATION_TIMEOUT_MS, TimeUnit.MILLISECONDS)) {
                    "Card details request failed: timeout"
                }
                check(result.get() == "ready") {
                    "Card details request failed: ${result.get()}"
                }
            } finally {
                Trace.endAsyncSection(CARD_DETAILS_TRACE_SECTION, TRACE_TOKEN)
                receiverContext.unregisterReceiver(receiver)
                executeShellCommand("input keyevent KEYCODE_BACK")
            }
        }
    }

    private fun registerResultReceiver(receiver: BroadcastReceiver): Context {
        val context = InstrumentationRegistry.getInstrumentation().context
        val filter = IntentFilter(PERFORMANCE_RESULT_ACTION)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            context.registerReceiver(
                receiver,
                filter,
                PERFORMANCE_RESULT_PERMISSION,
                null,
                Context.RECEIVER_EXPORTED,
            )
        } else {
            @Suppress("UnspecifiedRegisterReceiverFlag")
            context.registerReceiver(receiver, filter, PERFORMANCE_RESULT_PERMISSION, null)
        }
        return context
    }

    private fun executeShellCommand(command: String) =
        InstrumentationRegistry.getInstrumentation().uiAutomation.executeShellCommand(command)
            .use { parcelFileDescriptor ->
                java.io.FileInputStream(parcelFileDescriptor.fileDescriptor)
                    .bufferedReader()
                    .use { it.readText() }
            }

    companion object {
        private const val TARGET_PACKAGE = "com.example.nicardmanagementapp"
        private const val CONFIG_PATH_ARGUMENT = "niPerfConfigPath"
        private const val COLD_ITERATIONS_ARGUMENT = "niPerfColdIterations"
        private const val WARM_ITERATIONS_ARGUMENT = "niPerfWarmIterations"
        private const val PERFORMANCE_DEEP_LINK = "nicardbenchmark://card-details"
        private const val PERFORMANCE_RESULT_ACTION =
            "ae.network.nicardmanagementsdk.PERFORMANCE_RESULT"
        private const val PERFORMANCE_RESULT_EXTRA = "status"
        // Signature permission declared by the target's benchmark build.
        private const val PERFORMANCE_RESULT_PERMISSION =
            "com.example.nicardmanagementapp.permission.PERFORMANCE_RESULT"
        private const val CARD_DETAILS_TRACE_SECTION = "view-card-details"
        private const val REQUEST_LIFECYCLE_TRACE_SECTION = "card-details.request.lifecycle"
        private const val TRACE_TOKEN = 1
        private const val OPERATION_TIMEOUT_MS = 30_000L
    }
}

private data class PerformanceConfiguration(
    val configPath: String,
    val coldIterations: Int,
    val warmIterations: Int,
) {
    init {
        require(configPath.isNotBlank())
        require(coldIterations >= 1)
        require(warmIterations >= 1)
    }
}
