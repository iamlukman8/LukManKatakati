package com.lukman.katakati.ui.online

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.GroupAdd
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.WifiTethering
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lukman.katakati.i18n.LocalStrings
import com.lukman.katakati.ui.components.Panel
import com.lukman.katakati.ui.components.ScreenFrame
import com.lukman.katakati.ui.components.TableButton
import com.lukman.katakati.ui.theme.TableColors

@Composable
fun OnlineHomeScreen(onBack: () -> Unit, onInternet: () -> Unit, onHost: () -> Unit, onJoin: () -> Unit) {
    val s = LocalStrings.current
    ScreenFrame(title = s.modeOnline, onBack = onBack) {
        Column(
            Modifier
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
        ) {
            TableButton(
                text = s.internetPlayTitle,
                onClick = onInternet,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.Public,
                primary = true,
                subtitle = s.internetPlayDesc,
            )
            Spacer(Modifier.height(22.dp))
            Text(s.hotspotSectionTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))
            Panel(Modifier.fillMaxWidth()) {
                Text(s.onlineHowTitle, color = TableColors.GoldLight, style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(8.dp))
                s.onlineSteps.forEachIndexed { i, step ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text("${s.num(i + 1)}.", Modifier.width(24.dp), color = TableColors.GoldLight, fontWeight = FontWeight.Bold)
                        Text(step, color = TableColors.Cream, style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(s.onlineNoInternet, color = TableColors.Cream.copy(alpha = 0.7f), style = MaterialTheme.typography.bodySmall)
            }
            Spacer(Modifier.height(18.dp))
            TableButton(
                text = s.hostGame,
                onClick = onHost,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.WifiTethering,
                subtitle = s.hostGameDesc,
            )
            Spacer(Modifier.height(12.dp))
            TableButton(
                text = s.joinGame,
                onClick = onJoin,
                modifier = Modifier.fillMaxWidth(),
                icon = Icons.Filled.GroupAdd,
                subtitle = s.joinGameDesc,
            )
        }
    }
}
