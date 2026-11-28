package com.rojasdev.apprecconproject

import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.domain.model.needsPriceSetup
import androidx.compose.ui.res.stringResource
import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.view.animation.DecelerateInterpolator
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import com.rojasdev.apprecconproject.ui.components.DialogArt
import com.rojasdev.apprecconproject.ui.components.RecconDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.google.android.gms.ads.MobileAds
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.rojasdev.apprecconproject.domain.repository.AppPreferencesRepository
import com.rojasdev.apprecconproject.domain.repository.SettingsRepository
import com.rojasdev.apprecconproject.legacy.notification.AlarmNotifications
import com.rojasdev.apprecconproject.ui.AppNavigation
import com.rojasdev.apprecconproject.ui.Destination
import com.rojasdev.apprecconproject.ui.Home
import com.rojasdev.apprecconproject.ui.Welcome
import com.rojasdev.apprecconproject.ui.destinationForExtra
import com.rojasdev.apprecconproject.ui.theme.Motion
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.isReducedMotion
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.ZonedDateTime
import java.time.temporal.TemporalAdjusters
import javax.inject.Inject

/**
 * The only activity: system splash (Splash v5), first-run check, permissions, the weekly report
 * reminder, AdMob consent and the Compose navigation.
 */
@AndroidEntryPoint
class AppActivity : ComponentActivity() {

    @Inject lateinit var settingsRepository: SettingsRepository
    @Inject lateinit var appPreferences: AppPreferencesRepository

    private var startDestination by mutableStateOf<Destination?>(null)
    private var adsReady by mutableStateOf(false)
    private var notificationsDenied by mutableStateOf(false)

    private val notificationPermission =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            notificationsDenied = !granted
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        splash.setKeepOnScreenCondition { startDestination == null }
        splash.setOnExitAnimationListener { provider ->
            // Fade the splash out while its icon grows a little; the icon view can be null before API 31.
            val view = provider.view
            if (isReducedMotion()) return@setOnExitAnimationListener provider.remove()
            provider.iconView?.animate()?.scaleX(1.08f)?.scaleY(1.08f)
                ?.setDuration(Motion.Medium.toLong())?.setInterpolator(DecelerateInterpolator())?.start()
            view.animate().alpha(0f).setDuration(Motion.Medium.toLong()).setInterpolator(DecelerateInterpolator())
                .withEndAction { provider.remove() }.start()
        }
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)

        // A push notification may carry a link (CloudMessagingService).
        if (savedInstanceState == null) {
            intent.getStringExtra(EXTRA_URL)?.let { startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(it))) }
        }

        lifecycleScope.launch {
            // Both per-kilo prices are required (legacy checkRegister): welcome, then the price setup.
            startDestination = if (needsPriceSetup(settingsRepository.getActivePrice("yes")?.cost, settingsRepository.getActivePrice("no")?.cost)) Welcome else Home
        }
        askNotificationPermission()
        scheduleReportReminder()
        gatherAdsConsent()

        setContent {
            val themeMode by appPreferences.themeMode.collectAsStateWithLifecycle()
            val dark = themeMode.isDark(isSystemInDarkTheme())
            // Bar icons follow the chosen theme, not the system one.
            DisposableEffect(dark) {
                val bars = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT) { dark }
                enableEdgeToEdge(statusBarStyle = bars, navigationBarStyle = bars)
                onDispose {}
            }
            RecconTheme(darkTheme = dark) {
                startDestination?.let { start ->
                    AppNavigation(
                        startDestination = start,
                        openRoute = destinationForExtra(intent.getStringExtra(EXTRA_ROUTE)),
                        adsReady = adsReady
                    )
                }
                if (notificationsDenied) {
                    RecconDialog(
                        onDismissRequest = { notificationsDenied = false },
                        title = stringResource(R.string.notification_permission_title),
                        message = stringResource(R.string.notification_permission_message),
                        accent = MaterialTheme.colorScheme.primary,
                        art = DialogArt.Line(R.drawable.ic_notification),
                        confirmLabel = stringResource(R.string.notification_permission_ok),
                        onConfirm = { notificationsDenied = false }
                    )
                }
            }
        }
    }

    private fun askNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    /**
     * Saturday 8:00 reminder to generate the report (same time as the legacy app). A reminder needs
     * no exact time, so an inexact alarm is used: no SCHEDULE_EXACT_ALARM permission and no trip to
     * the system settings on every start. A fixed request code replaces the pending alarm instead of
     * adding one per app start.
     */
    private fun scheduleReportReminder() {
        val pendingIntent = PendingIntent.getBroadcast(
            applicationContext,
            REMINDER_REQUEST_CODE,
            Intent(applicationContext, AlarmNotifications::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val alarmManager = getSystemService(Context.ALARM_SERVICE) as AlarmManager
        alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, nextSaturdayAt8(ZonedDateTime.now()), pendingIntent)
    }

    /** Google UMP consent first; ads are initialised only when they may be requested. */
    private fun gatherAdsConsent() {
        val consent = UserMessagingPlatform.getConsentInformation(this)
        val params = ConsentRequestParameters.Builder().setTagForUnderAgeOfConsent(false).build()
        consent.requestConsentInfoUpdate(
            this,
            params,
            {
                UserMessagingPlatform.loadAndShowConsentFormIfRequired(this) {
                    if (consent.canRequestAds()) initAds()
                }
            },
            { if (consent.canRequestAds()) initAds() }
        )
        // Consent given in a previous session: no need to wait for the update.
        if (consent.canRequestAds()) initAds()
    }

    private fun initAds() {
        if (adsReady) return
        MobileAds.initialize(this)
        adsReady = true
    }

    companion object {
        const val EXTRA_URL = "url"
        const val EXTRA_ROUTE = "route"
        private const val REMINDER_REQUEST_CODE = 8
    }
}

/** Next Saturday at 8:00 strictly after [now] (a Saturday after 8:00 moves to the next week). */
internal fun nextSaturdayAt8(now: ZonedDateTime): Long {
    val saturday = now.toLocalDate().with(TemporalAdjusters.nextOrSame(DayOfWeek.SATURDAY))
    var alarm = saturday.atTime(8, 0).atZone(now.zone)
    if (!alarm.isAfter(now)) alarm = saturday.plusWeeks(1).atTime(8, 0).atZone(now.zone)
    return alarm.toInstant().toEpochMilli()
}
