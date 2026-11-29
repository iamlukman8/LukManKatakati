package com.lukman.katakati.ui.internet

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lukman.katakati.i18n.AppStrings
import com.lukman.katakati.online.AccountError
import com.lukman.katakati.online.Presence
import com.lukman.katakati.online.Usernames
import com.lukman.katakati.ui.components.PlayerAvatar
import com.lukman.katakati.ui.theme.TableColors

val OnlineGreen = Color(0xFF4CD964)

/** Avatar with a green dot while the player has the app open. */
@Composable
fun OnlineAvatar(name: String, uid: String, presence: Presence?, size: Dp = 40.dp) {
    Box {
        PlayerAvatar(name, uid.hashCode(), false, size)
        if (presence != null) {
            val dot = (size.value * 0.3f).dp
            Box(
                Modifier
                    .align(Alignment.BottomEnd)
                    .size(dot)
                    .clip(CircleShape)
                    .background(if (presence.online) OnlineGreen else Color(0xFF8A8A8A))
                    .border(2.dp, Color(0xFF0F3A22), CircleShape),
            )
        }
    }
}

fun AppStrings.presenceText(presence: Presence): String = when {
    presence.online && presence.playing -> onlinePlaying
    presence.online -> onlineNow
    presence.lastSeen > 0L -> lastSeenAt(formatDateTime(presence.lastSeen))
    else -> offlineNow
}

/** One player in a list: avatar, name, @username, status line and actions on the right. */
@Composable
fun PlayerRow(
    uid: String,
    name: String,
    username: String,
    status: String?,
    presence: Presence?,
    onClick: (() -> Unit)?,
    statusColor: Color = TableColors.Cream.copy(alpha = 0.7f),
    trailing: @Composable RowScope.() -> Unit = {},
) {
    val base = Modifier
        .fillMaxWidth()
        .clip(RoundedCornerShape(12.dp))
    Row(
        (if (onClick != null) base.clickable(onClick = onClick) else base).padding(vertical = 6.dp, horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        OnlineAvatar(name, uid, presence)
        Spacer(Modifier.width(10.dp))
        Column(Modifier.weight(1f)) {
            Text(name, color = TableColors.Cream, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (username.isNotEmpty()) {
                Text("@$username", color = TableColors.GoldLight.copy(alpha = 0.85f), fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (status != null) {
                Text(status, color = statusColor, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
        trailing()
    }
}

@Composable
fun onlineFieldColors(): TextFieldColors = OutlinedTextFieldDefaults.colors(
    focusedTextColor = TableColors.Cream,
    unfocusedTextColor = TableColors.Cream,
    focusedBorderColor = TableColors.Gold,
    unfocusedBorderColor = TableColors.PanelBorder,
    focusedLabelColor = TableColors.GoldLight,
    unfocusedLabelColor = TableColors.Cream.copy(alpha = 0.7f),
    cursorColor = TableColors.GoldLight,
    focusedSupportingTextColor = TableColors.Cream.copy(alpha = 0.7f),
    unfocusedSupportingTextColor = TableColors.Cream.copy(alpha = 0.6f),
)

@Composable
fun OnlineTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    hint: String? = null,
    password: Boolean = false,
    ascii: Boolean = false,
    imeAction: ImeAction = ImeAction.Next,
    enabled: Boolean = true,
) {
    OutlinedTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier.fillMaxWidth(),
        singleLine = true,
        enabled = enabled,
        label = { Text(label) },
        supportingText = if (hint != null) {
            { Text(hint) }
        } else {
            null
        },
        visualTransformation = if (password) PasswordVisualTransformation() else VisualTransformation.None,
        keyboardOptions = KeyboardOptions(
            keyboardType = when {
                password -> KeyboardType.Password
                ascii -> KeyboardType.Ascii
                else -> KeyboardType.Text
            },
            imeAction = imeAction,
        ),
        colors = onlineFieldColors(),
    )
}

fun AppStrings.accountErrorText(error: AccountError): String = when (error) {
    AccountError.USERNAME_SHORT -> usernameTooShort(Usernames.MIN_LENGTH)
    AccountError.USERNAME_LONG -> usernameTooLong(Usernames.MAX_LENGTH)
    AccountError.USERNAME_START -> usernameMustStartWithLetter
    AccountError.USERNAME_CHARS -> usernameAllowedChars
    AccountError.USERNAME_TAKEN -> usernameTaken
    AccountError.NAME_EMPTY -> nameEmpty
    AccountError.PASSWORD_SHORT -> passwordTooShort(Usernames.MIN_PASSWORD)
    AccountError.WRONG_LOGIN -> wrongLogin
    AccountError.NETWORK -> noInternet
    AccountError.TOO_MANY_TRIES -> tooManyTries
    AccountError.SERVER_RULES -> serverRulesProblem
    AccountError.UNKNOWN -> somethingWentWrong
}

@Composable
fun ErrorText(text: String, modifier: Modifier = Modifier) {
    Text(text, modifier, color = TableColors.Danger, style = MaterialTheme.typography.bodyMedium)
}
