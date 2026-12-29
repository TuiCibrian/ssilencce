package com.ssilencce.ui.screen.update

import android.content.DialogInterface
import android.os.Bundle
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ssilencce.R
import com.ssilencce.data.remote.github.model.GitHubRelease
import com.ssilencce.extensions.openUrl
import com.ssilencce.extensions.showToast
import com.ssilencce.ui.component.compose.container.AuroraModalContent
import com.ssilencce.ui.component.compose.container.AuroraModalDialogFragment
import dev.jeziellago.compose.markdowntext.MarkdownText
import org.koin.androidx.viewmodel.ext.android.activityViewModel

/**
 * Update check result. Both the available-update and up-to-date states use the shared centred
 * modal; release notes scroll inside it and More info/Download keep their original actions.
 * Closing the dialog without downloading still marks the release as ignored.
 */
class UpdateDialog : AuroraModalDialogFragment() {
    private val viewModel by activityViewModel<UpdateViewModel>()

    private var release: GitHubRelease? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        release = viewModel.latestRelease
    }

    @Composable
    override fun ModalContent() {
        val context = LocalContext.current
        val currentRelease = release
        if (currentRelease != null && currentRelease.isNewer(context)) {
            val dismissWithoutDownload = {
                currentRelease.setIgnored()
                dismissAllowingStateLoss()
            }
            AuroraModalContent(
                title = stringResource(R.string.update_available_title),
                onDismissRequest = dismissWithoutDownload,
                dismissLabel = stringResource(R.string.close_action),
                confirmLabel = stringResource(R.string.download_action),
                onDismiss = dismissWithoutDownload,
                onConfirm = {
                    viewModel.downloadUpdate(context, currentRelease)
                    context.showToast(R.string.downloading_update)
                    dismissAllowingStateLoss()
                },
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp),
                ) {
                    Text(
                        text = currentRelease.name,
                        style = MaterialTheme.typography.titleMedium,
                    )
                    if (currentRelease.body.isNotEmpty()) {
                        MarkdownText(
                            markdown = currentRelease.body,
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 320.dp)
                                    .verticalScroll(rememberScrollState())
                                    .padding(top = 8.dp),
                        )
                    }
                    TextButton(
                        onClick = { context.openUrl(currentRelease.url) },
                        modifier = Modifier.padding(top = 4.dp),
                    ) {
                        Text(stringResource(R.string.more_info_action))
                    }
                }
            }
        } else {
            AuroraModalContent(
                title = stringResource(R.string.update_title),
                supportingText = stringResource(R.string.the_app_is_up_to_date),
                onDismissRequest = { dismissAllowingStateLoss() },
                confirmLabel = stringResource(android.R.string.ok),
                onConfirm = { dismissAllowingStateLoss() },
            )
        }
    }

    override fun onCancel(dialog: DialogInterface) {
        super.onCancel(dialog)
        release?.setIgnored()
    }
}
