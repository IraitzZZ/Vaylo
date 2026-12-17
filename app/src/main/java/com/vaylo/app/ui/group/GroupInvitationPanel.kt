package com.vaylo.app.ui.group

import android.graphics.Bitmap
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.google.zxing.BarcodeFormat
import com.google.zxing.qrcode.QRCodeWriter
import com.journeyapps.barcodescanner.CaptureActivity
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions
import com.vaylo.app.R
import com.vaylo.app.ui.PrimaryAction
import com.vaylo.app.ui.SecondaryAction
import com.vaylo.app.communication.mesh.GroupInvite

class InviteScannerActivity : CaptureActivity()

@Composable
internal fun GroupInvitationEntry(start: (GroupInvite, Boolean) -> Unit) {
    var codeEntry by rememberSaveable { mutableStateOf(false) }
    var rawCode by rememberSaveable { mutableStateOf("") }
    var invalid by rememberSaveable { mutableStateOf(false) }
    val prompt = stringResource(R.string.invite_scan_prompt)
    val scanner = rememberLauncherForActivityResult(ScanContract()) { result ->
        val scanned = result.contents
        if (scanned != null) {
            val invite = GroupInvite.fromQr(scanned)
            if (invite == null) {
                codeEntry = true
                invalid = true
            } else {
                codeEntry = false
                invalid = false
                start(invite, false)
            }
        }
    }
    PrimaryAction(onClick = { start(GroupInvite.create(), true) }, modifier = Modifier.fillMaxWidth()) {
        Icon(painterResource(R.drawable.ic_plus), null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.invite_create))
    }
    SecondaryAction(
        onClick = {
            codeEntry = false
            invalid = false
            scanner.launch(ScanOptions().apply {
                setDesiredBarcodeFormats(ScanOptions.QR_CODE)
                setPrompt(prompt)
                setBeepEnabled(false)
                setCaptureActivity(InviteScannerActivity::class.java)
                setOrientationLocked(true)
            })
        },
        modifier = Modifier.fillMaxWidth(),
    ) {
        Icon(painterResource(R.drawable.ic_scan), null, Modifier.size(20.dp))
        Spacer(Modifier.width(8.dp))
        Text(stringResource(R.string.invite_join))
    }
    if (!codeEntry) {
        TextButton(onClick = { codeEntry = true }) { Text(stringResource(R.string.invite_use_code)) }
    } else {
        OutlinedTextField(
            value = rawCode,
            onValueChange = {
                if (it.length <= 16) {
                    rawCode = it
                    invalid = false
                }
            },
            label = { Text(stringResource(R.string.invite_code_label)) },
            isError = invalid,
            supportingText = if (invalid) {
                { Text(stringResource(R.string.invite_invalid)) }
            } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )
        PrimaryAction(enabled = rawCode.isNotBlank(), onClick = {
            val invite = GroupInvite.fromCode(rawCode)
            if (invite == null) invalid = true else start(invite, false)
        }) { Text(stringResource(R.string.invite_submit)) }
    }
}

@Composable
internal fun InvitationCard(invitation: GroupInvite, expanded: Boolean, toggle: () -> Unit) {
    SecondaryAction(onClick = toggle) {
        Text(stringResource(if (expanded) R.string.invite_hide else R.string.invite_share))
    }
    if (expanded) {
        val bitmap = remember(invitation) {
            val size = 264
            val qr = QRCodeWriter().encode(invitation.qrText, BarcodeFormat.QR_CODE, size, size)
            val pixels = IntArray(size * size) { index ->
                if (qr[index % size, index / size]) android.graphics.Color.BLACK else android.graphics.Color.WHITE
            }
            Bitmap.createBitmap(pixels, size, size, Bitmap.Config.ARGB_8888).asImageBitmap()
        }
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Image(
                bitmap = bitmap,
                contentDescription = stringResource(R.string.invite_qr_description),
                modifier = Modifier.widthIn(max = 224.dp).fillMaxWidth().aspectRatio(1f),
                filterQuality = FilterQuality.None,
            )
            Text(invitation.displayCode, style = MaterialTheme.typography.headlineSmall)
            Text(stringResource(R.string.invite_share_hint), style = MaterialTheme.typography.bodyMedium)
        }
    }
}
