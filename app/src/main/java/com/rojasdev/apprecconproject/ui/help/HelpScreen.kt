package com.rojasdev.apprecconproject.ui.help

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.components.DialogArt
import com.rojasdev.apprecconproject.ui.components.RecconDialog
import com.rojasdev.apprecconproject.ui.components.RecconTopBar
import kotlinx.coroutines.launch

private tailrec fun Context.findActivity(): Activity? =
    this as? Activity ?: (this as? ContextWrapper)?.baseContext?.findActivity()

@Composable
fun HelpScreen(onBack: () -> Unit, adsReady: Boolean) {
    val context = LocalContext.current
    val noAppMessage = stringResource(R.string.help_no_facebook)
    val snackbar = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    var noWhatsApp by remember { mutableStateOf(false) }
    val adError = stringResource(R.string.help_support_error)
    val message = stringResource(R.string.help_whatsapp_message)
    val version = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { RecconTopBar(stringResource(R.string.help_title), MaterialTheme.colorScheme.primary, onBack) },
        snackbarHost = { SnackbarHost(snackbar) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            HelpCard(R.drawable.ic_headset, R.string.help_whatsapp_title, R.string.help_whatsapp_body) {
                Button(
                    onClick = {
                        try {
                            // Legacy behaviour: whatsapp:// URI, and a missing WhatsApp ends in the Play Store offer.
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(whatsAppUri(SUPPORT_PHONE, message))))
                        } catch (e: ActivityNotFoundException) {
                            noWhatsApp = true
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.help_whatsapp_button)) }
            }

            Text(stringResource(R.string.help_guide_title), style = MaterialTheme.typography.titleMedium)
            listOf(
                R.string.help_guide_recollection_title to R.string.help_guide_recollection_body,
                R.string.help_guide_labor_title to R.string.help_guide_labor_body,
                R.string.help_guide_reports_title to R.string.help_guide_reports_body,
                R.string.help_guide_prices_title to R.string.help_guide_prices_body
            ).forEach { (t, b) -> HelpCard(null, t, b) {} }

            HelpCard(R.drawable.ic_no_dates_line, R.string.help_faq_calendar_title, R.string.help_faq_calendar_body) {}
            HelpCard(R.drawable.ic_empty_box, R.string.help_faq_report_title, R.string.help_faq_report_body) {}

            HelpCard(null, R.string.help_support_title, R.string.help_support_body) {
                Button(
                    enabled = adsReady,
                    onClick = {
                        val activity = context.findActivity() ?: return@Button
                        InterstitialAd.load(activity, SUPPORT_AD_UNIT, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
                            override fun onAdLoaded(ad: InterstitialAd) = ad.show(activity)
                            override fun onAdFailedToLoad(error: LoadAdError) {
                                scope.launch { snackbar.showSnackbar(adError) }
                            }
                        })
                    },
                    modifier = Modifier.fillMaxWidth()
                ) { Text(stringResource(R.string.help_support_button)) }
                if (!adsReady) {
                    Text(stringResource(R.string.help_support_unavailable), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }

            // Our social networks and website.
            HelpCard(null, R.string.help_social_title, R.string.help_social_body) {
                listOf(FACEBOOK_URL to R.string.help_facebook_button, TIKTOK_URL to R.string.help_tiktok_button, WEBSITE_URL to R.string.help_website_button).forEach { (url, label) ->
                    TextButton(onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                        } catch (e: ActivityNotFoundException) {
                            scope.launch { snackbar.showSnackbar(noAppMessage) }
                        }
                    }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(label)) }
                }
            }

            Text(
                stringResource(R.string.help_version, version),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
        }
    }

    if (noWhatsApp) {
        RecconDialog(
            onDismissRequest = { noWhatsApp = false },
            title = stringResource(R.string.help_no_whatsapp_title),
            message = stringResource(R.string.help_no_whatsapp_body),
            accent = MaterialTheme.colorScheme.primary,
            art = DialogArt.Line(R.drawable.ic_alert),
            confirmLabel = stringResource(R.string.help_play_store),
            onConfirm = {
                noWhatsApp = false
                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PLAY_STORE_WHATSAPP)))
            },
            dismissLabel = stringResource(R.string.help_ready)
        )
    }
}

@Composable
private fun HelpCard(icon: Int?, title: Int, body: Int, action: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (icon != null) Icon(painterResource(icon), null, Modifier.size(24.dp), tint = MaterialTheme.colorScheme.primary)
                Text(stringResource(title), style = MaterialTheme.typography.titleSmall)
            }
            Text(stringResource(body), style = MaterialTheme.typography.bodyMedium)
            action()
        }
    }
}
