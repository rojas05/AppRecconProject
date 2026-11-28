package com.rojasdev.apprecconproject.ui.help

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.ui.layout.ContentScale
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.rojasdev.apprecconproject.R
import com.rojasdev.apprecconproject.ui.theme.Outfit
import com.rojasdev.apprecconproject.ui.theme.RecconTheme
import com.rojasdev.apprecconproject.ui.theme.Sora

/**
 * A person credited in Ayuda › Desarrollado por. A card with [visible] false is kept ready in the code but not shown,
 * until its owner confirms the data.
 */
internal data class Developer(
    val name: String,
    @StringRes val role: Int,
    val github: String?,
    val email: String?,
    val visible: Boolean = true,
    /** Profile picture bundled in the app (works offline); the initials are shown without one. */
    @DrawableRes val photo: Int? = null
)

internal val DEVELOPERS = listOf(
    Developer("Juan D. Vidal", R.string.help_role_developer, github = "JuanD-coder", email = "juandvidal2004@gmail.com", photo = R.drawable.dev_juan_vidal),
    // Hidden on purpose (request of Juan D. Vidal, 2026-11-28): Cristian has to confirm his data first.
    // Known from the repository history: creator of rojas05/AppRecconProject, publishes Reccon on Google Play as RojasDev.
    // To show the card: fill in his role/email if needed and set visible = true.
    Developer("Cristian", R.string.help_role_creator, github = "rojas05", email = null, visible = false)
)

/** One developer: initials, name and role, and buttons to the GitHub profile and the contact email. */
@Composable
internal fun DeveloperCard(developer: Developer, onOpenGitHub: (String) -> Unit, onEmail: (String) -> Unit) {
    val colors = RecconTheme.colors.accounting
    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Box(Modifier.size(64.dp).clip(CircleShape).background(colors.accent), contentAlignment = Alignment.Center) {
                if (developer.photo != null) {
                    Image(painterResource(developer.photo), contentDescription = stringResource(R.string.help_credits_photo_cd, developer.name), contentScale = ContentScale.Crop, modifier = Modifier.matchParentSize())
                } else {
                    Text(initials(developer.name), fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 20.sp, color = colors.onAccent)
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(developer.name, fontFamily = Sora, fontWeight = FontWeight.Bold, fontSize = 17.sp, color = MaterialTheme.colorScheme.onSurface)
                Text(stringResource(developer.role), fontFamily = Outfit, fontSize = 14.sp, color = colors.onSoft)
                listOfNotNull(developer.github?.let { "github.com/$it" }, developer.email).forEach {
                    Text(it, fontFamily = Outfit, fontSize = 14.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            developer.github?.let { user ->
                CreditButton(painterResource(R.drawable.ic_social_github), stringResource(R.string.help_credits_github), stringResource(R.string.help_credits_github_cd, developer.name), Modifier.weight(1f)) {
                    onOpenGitHub("https://github.com/$user")
                }
            }
            developer.email?.let { email ->
                CreditButton(rememberVectorPainter(Icons.Outlined.Email), stringResource(R.string.help_credits_email), stringResource(R.string.help_credits_email_cd, developer.name), Modifier.weight(1f)) {
                    onEmail(email)
                }
            }
        }
    }
}

@Composable
private fun CreditButton(
    icon: Painter,
    label: String,
    description: String,
    modifier: Modifier,
    onClick: () -> Unit
) {
    val primary = MaterialTheme.colorScheme.primary
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.5.dp, primary),
        colors = ButtonDefaults.outlinedButtonColors(contentColor = primary),
        // The visible label is short ("@user", "Correo"); screen readers also hear whose it is.
        modifier = modifier.heightIn(min = 48.dp).semantics { contentDescription = description }
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(18.dp))
        Text(
            label, Modifier.padding(start = 8.dp), fontFamily = Outfit, fontWeight = FontWeight.Bold, fontSize = 14.sp,
            maxLines = 1, overflow = TextOverflow.Ellipsis
        )
    }}

/** "Juan D. Vidal" -> "JV": first letters of the first and last words. */
internal fun initials(name: String): String {
    val words = name.split(' ').filter { it.isNotBlank() }
    return (words.take(1) + words.drop(1).takeLast(1)).joinToString("") { it.first().uppercase() }
}
