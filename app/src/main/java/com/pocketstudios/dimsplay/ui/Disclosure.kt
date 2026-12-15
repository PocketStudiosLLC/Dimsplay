package com.pocketstudios.dimsplay.ui

import androidx.annotation.StringRes
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.sp
import com.pocketstudios.dimsplay.R

/**
 * Explanations shown in the app before Dimsplay sends the user to a system permission prompt or
 * settings page. Extra dark's is Google Play's prominent disclosure for the Accessibility API: it
 * must say what the service does and does not access, and the user must agree before it is enabled.
 */
enum class Disclosure(@StringRes val title: Int, @StringRes val body: Int, @StringRes val confirm: Int) {
    EXTRA_DARK(R.string.extra_dark_disclosure_title, R.string.extra_dark_disclosure_body, R.string.extra_dark_disclosure_agree),
    NOTIFICATIONS(R.string.notifications_disclosure_title, R.string.notifications_disclosure_body, R.string.disclosure_continue),
}

@Composable
fun DisclosureDialog(disclosure: Disclosure, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = DimColors.Surface,
        title = { Text(stringResource(disclosure.title), style = DimType.CardLabel.copy(fontSize = 18.sp)) },
        text = { Text(stringResource(disclosure.body), style = DimType.CardCaption.copy(fontSize = 14.sp, lineHeight = 20.sp)) },
        confirmButton = {
            TextButton(onClick = onConfirm, modifier = Modifier.testTag(TAG_DISCLOSURE_CONFIRM)) {
                Text(stringResource(disclosure.confirm), color = DimColors.Accent)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss, modifier = Modifier.testTag(TAG_DISCLOSURE_DISMISS)) {
                Text(stringResource(R.string.not_now), color = DimColors.Muted)
            }
        },
        modifier = Modifier.testTag("disclosure_${disclosure.name}"),
    )
}

const val TAG_DISCLOSURE_CONFIRM = "disclosureConfirm"
const val TAG_DISCLOSURE_DISMISS = "disclosureDismiss"
