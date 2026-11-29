package com.lukman.katakati.ui.about

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Copyright
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.game.RulesContent
import com.lukman.katakati.ui.splash.CardFan
import com.lukman.katakati.ui.theme.TableColors

object AppInfo {
    const val NAME = "ফুটাফুটি তাশ"
    const val VERSION = "2.1.0"
    const val DEVELOPER = "LukMan LuMan"
    const val CONTACT = "01771848594"
    const val COPYRIGHT = "Copyright © 2026 LukMan. All Rights Reserved."
}

@Composable
fun AboutScreen(onBack: () -> Unit) {
    val s = LocalStrings.current
    val context = LocalContext.current
    ScreenFrame(title = s.about, onBack = onBack) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            CardFan(spread = 1f, cardWidth = 60.dp)
            Spacer(Modifier.height(8.dp))
            Text(AppInfo.NAME, color = TableColors.GoldLight, fontSize = 28.sp, fontWeight = FontWeight.ExtraBold, textAlign = TextAlign.Center)
            Text(s.versionLabel(AppInfo.VERSION), color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(16.dp))

            Panel(Modifier.fillMaxWidth()) {
                InfoRow(Icons.Filled.Info, s.appNameLabel, AppInfo.NAME)
                InfoRow(Icons.Filled.Person, s.developedBy, AppInfo.DEVELOPER)
                InfoRow(
                    Icons.Filled.Phone,
                    s.contact,
                    AppInfo.CONTACT,
                    onClick = {
                        try {
                            context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:${AppInfo.CONTACT}")))
                        } catch (e: ActivityNotFoundException) {
                            // No dialer on this device; nothing to do.
                        }
                    },
                )
                InfoRow(Icons.Filled.Code, s.builtWith, "Kotlin · Jetpack Compose · Room · Firebase")
                InfoRow(Icons.Filled.Copyright, s.copyrightLabel, AppInfo.COPYRIGHT)
            }
            Spacer(Modifier.height(14.dp))

            Panel(Modifier.fillMaxWidth()) {
                Text(s.aboutGameTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(6.dp))
                Text(s.aboutGameText, color = TableColors.Cream, style = MaterialTheme.typography.bodyMedium)
            }
            Spacer(Modifier.height(14.dp))

            Panel(Modifier.fillMaxWidth()) {
                Text(s.rules, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                RulesContent()
            }
            Spacer(Modifier.height(20.dp))
            Text(AppInfo.COPYRIGHT, color = TableColors.Cream.copy(alpha = 0.55f), style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun InfoRow(icon: ImageVector, label: String, value: String, onClick: (() -> Unit)? = null) {
    val base = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(10.dp))
    Row(
        (if (onClick != null) base.clickable(onClick = onClick) else base).padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = TableColors.GoldLight, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(label, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.labelMedium)
            Text(
                value,
                color = if (onClick != null) TableColors.GoldLight else TableColors.Cream,
                style = MaterialTheme.typography.titleSmall,
            )
        }
    }
}
