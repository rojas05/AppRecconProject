package com.rojasdev.apprecconproject.ui.help

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.Sora
import androidx.compose.ui.semantics.Role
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
import androidx.compose.material3.SnackbarHostState
import com.rojasdev.apprecconproject.ui.components.NoticeKind
import com.rojasdev.apprecconproject.ui.components.RecconSnackbarHost
import com.rojasdev.apprecconproject.ui.components.noticeKindFor
import com.rojasdev.apprecconproject.ui.components.showNotice
import androidx.compose.material3.Text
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
    val modules = RecconTheme.colors

    val noEmailMessage = stringResource(R.string.help_credits_no_email)
    fun sendEmail(address: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")).putExtra(Intent.EXTRA_SUBJECT, "Reccon"))
        } catch (e: ActivityNotFoundException) {
            scope.launch { snackbar.showNotice(noEmailMessage, NoticeKind.Error) }
        }
    }

    fun openLink(url: String) {
        try {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            scope.launch { snackbar.showNotice(noAppMessage, NoticeKind.Error) }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { RecconTopBar(stringResource(R.string.help_title), MaterialTheme.colorScheme.primary, onBack, icon = painterResource(R.drawable.ic_headset)) },
        snackbarHost = { RecconSnackbarHost(snackbar, MaterialTheme.colorScheme.primary, MaterialTheme.colorScheme.onPrimary) }
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            ContactHero(
                onWhatsApp = {
                    try {
                        // Legacy behaviour: whatsapp:// URI, and a missing WhatsApp ends in the Play Store offer.
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(whatsAppUri(SUPPORT_PHONE, message))))
                    } catch (e: ActivityNotFoundException) {
                        noWhatsApp = true
                    }
                }
            )

            SectionTitle(R.string.help_social_title)
            HelpGroup {
                val socials = listOf(
                    Triple(R.drawable.ic_social_facebook, R.string.help_social_facebook to R.string.help_social_facebook_handle, FACEBOOK_URL),
                    Triple(R.drawable.ic_social_tiktok, R.string.help_social_tiktok to R.string.help_social_tiktok_handle, TIKTOK_URL),
                    Triple(R.drawable.ic_social_web, R.string.help_social_web to R.string.help_social_web_handle, WEBSITE_URL)
                )
                socials.forEachIndexed { i, (icon, texts, url) ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 76.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    val name = stringResource(texts.first)
                    SocialRow(icon, name, stringResource(texts.second), stringResource(R.string.help_social_open_cd, name)) { openLink(url) }
                }
            }

            SectionTitle(R.string.help_guide_title)
            HelpGroup {
                val guide = listOf(
                    Triple(R.drawable.ic_coffee_cherry, R.string.help_guide_recollection_title to R.string.help_guide_recollection_body, modules.recollection),
                    Triple(R.drawable.ic_hoe, R.string.help_guide_labor_title to R.string.help_guide_labor_body, modules.labor),
                    Triple(R.drawable.ic_receipt, R.string.help_guide_reports_title to R.string.help_guide_reports_body, modules.accounting),
                    Triple(R.drawable.ic_price, R.string.help_guide_prices_title to R.string.help_guide_prices_body, modules.accounting)
                )
                guide.forEachIndexed { i, (icon, texts, colors) ->
                    if (i > 0) HorizontalDivider(Modifier.padding(start = 76.dp), color = MaterialTheme.colorScheme.outlineVariant)
                    Row(Modifier.padding(16.dp), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        IconTile(icon, colors.tile, colors.onTile)
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(stringResource(texts.first), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
                            Text(stringResource(texts.second), fontFamily = Outfit, fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }

            SectionTitle(R.string.help_faq_title)
            HelpGroup {
                FaqItem(R.string.help_faq_calendar_title, R.string.help_faq_calendar_body)
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                FaqItem(R.string.help_faq_report_title, R.string.help_faq_report_body)
            }

            // "Apoye a Reccon": rewarded-style interstitial, only offered when the ads consent allows it.
            HelpGroup(container = modules.accounting.soft) {
                Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(stringResource(R.string.help_support_title), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 18.sp, color = modules.accounting.onSoft)
                    Text(stringResource(R.string.help_support_body), fontFamily = Outfit, fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)
                    Button(
                        enabled = adsReady,
                        onClick = {
                            val activity = context.findActivity() ?: return@Button
                            InterstitialAd.load(activity, SUPPORT_AD_UNIT, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
                                override fun onAdLoaded(ad: InterstitialAd) = ad.show(activity)
                                override fun onAdFailedToLoad(error: LoadAdError) {
                                    scope.launch { snackbar.showNotice(adError, NoticeKind.Error) }
                                }
                            })
                        },
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    ) { Text(stringResource(R.string.help_support_button), fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 16.sp) }
                    if (!adsReady) {
                        Text(stringResource(R.string.help_support_unavailable), fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            val credited = DEVELOPERS.filter { it.visible }
            if (credited.isNotEmpty()) {
                SectionTitle(R.string.help_credits_title)
                HelpGroup {
                    credited.forEachIndexed { i, developer ->
                        if (i > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        DeveloperCard(developer, onOpenGitHub = ::openLink, onEmail = ::sendEmail)
                    }
                }
            }

            Text(
                stringResource(R.string.help_version, version),
                fontFamily = Outfit, fontSize = 14.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)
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

/** WhatsApp-like green: dark ink on it reads at about 9:1, so it works in light and dark themes. */
private val WhatsAppGreen = Color(0xFF25D366)

@Composable
private fun ContactHero(onWhatsApp: () -> Unit) {
    val soft = RecconTheme.colors.accounting
    Card(
        shape = RoundedCornerShape(28.dp),
        colors = CardDefaults.cardColors(containerColor = soft.soft),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Box(Modifier.size(64.dp).clip(CircleShape).background(soft.accent), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_headset), null, Modifier.size(32.dp), tint = soft.onAccent)
                }
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(stringResource(R.string.help_hero_title), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 22.sp, color = soft.onSoft)
                    Text(stringResource(R.string.help_hero_body), fontFamily = Outfit, fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Button(
                onClick = onWhatsApp,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen, contentColor = Color(0xFF0F1C12)),
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            ) {
                Icon(painterResource(R.drawable.ic_social_whatsapp), null, Modifier.size(24.dp))
                Text(stringResource(R.string.help_whatsapp_button), Modifier.padding(start = 10.dp), fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 16.sp)
            }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(R.string.help_hero_phone_label), fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    stringResource(R.string.help_hero_phone), Modifier.padding(start = 8.dp),
                    fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = soft.onSoft
                )
            }
        }
    }
}

@Composable
private fun SectionTitle(title: Int) {
    Text(
        stringResource(title), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 18.sp,
        color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.padding(top = 6.dp, start = 4.dp)
    )
}

@Composable
private fun HelpGroup(container: Color = MaterialTheme.colorScheme.surface, content: @Composable () -> Unit) {
    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = container),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) { Column { content() } }
}

@Composable
private fun IconTile(icon: Int, container: Color, tint: Color) {
    Box(Modifier.size(44.dp).clip(RoundedCornerShape(14.dp)).background(container), contentAlignment = Alignment.Center) {
        Icon(painterResource(icon), null, Modifier.size(24.dp), tint = tint)
    }
}

@Composable
private fun SocialRow(icon: Int, name: String, handle: String, openDescription: String, onClick: () -> Unit) {
    val colors = RecconTheme.colors.accounting
    Row(
        Modifier.fillMaxWidth().heightIn(min = 68.dp)
            .clickable(onClickLabel = openDescription, role = Role.Button, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        IconTile(icon, colors.tile, colors.onTile)
        Column(Modifier.weight(1f)) {
            Text(name, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = MaterialTheme.colorScheme.onSurface)
            Text(handle, fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Icon(painterResource(R.drawable.ic_chevron_forward), null, tint = MaterialTheme.colorScheme.primary)
    }
}

@Composable
private fun FaqItem(title: Int, body: Int) {
    var open by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth().clickable(
            onClickLabel = stringResource(if (open) R.string.help_collapse_cd else R.string.help_expand_cd),
            role = Role.Button
        ) { open = !open }.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(title), Modifier.weight(1f), fontFamily = Sora, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurface)
            Icon(
                painterResource(R.drawable.ic_chevron_forward), null,
                Modifier.size(20.dp).rotate(if (open) 90f else 0f),
                tint = MaterialTheme.colorScheme.primary
            )
        }
        if (open) Text(stringResource(body), fontFamily = Outfit, fontSize = 15.sp, lineHeight = 21.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
