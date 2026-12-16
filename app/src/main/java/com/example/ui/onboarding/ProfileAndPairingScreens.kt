package com.example.ui.onboarding

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.QrCode2
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.CoupleInvite
import com.example.data.InviteStatus
import com.example.data.UserProfile
import com.example.ui.components.AnimatedSunnyCompanionBanner
import com.example.ui.components.BouncyButton
import com.example.ui.components.KangenBouncingDots
import com.example.ui.components.KangenQrCodeCard
import com.example.ui.components.TactileCard
import com.example.ui.components.sunnyTextFieldColors
import com.example.ui.theme.CrispWhite
import com.example.ui.theme.FreshMintDeep
import com.example.ui.theme.JetBrainsMonoFamily
import com.example.ui.theme.KangenTheme
import com.example.ui.theme.SkyDeep

@Composable
fun PairingSheetContent(
    profile: UserProfile,
    createdInvites: List<CoupleInvite>,
    requestedInvites: List<CoupleInvite>,
    isBusy: Boolean,
    onCreateInvite: () -> Unit,
    onRequestCode: (String) -> Unit,
    onApproveInvite: (CoupleInvite) -> Unit,
    onDeclineInvite: (String) -> Unit,
    onCancelInvite: (String) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = KangenTheme.colors
    val context = LocalContext.current
    var partnerCodeInput by rememberSaveable { mutableStateOf("") }
    var copiedBanner by remember { mutableStateOf(false) }

    val incomingApproval = createdInvites.firstOrNull { it.status == InviteStatus.AWAITING_APPROVAL }
    val openInvite = createdInvites.firstOrNull { it.status == InviteStatus.OPEN }
    val outgoingPending = requestedInvites.firstOrNull { it.status == InviteStatus.AWAITING_APPROVAL }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Hubungkan Pasangan",
                    style = MaterialTheme.typography.headlineLarge,
                    color = p.ink
                )
                Text(
                    text = "Persetujuan dua arah · Opsional",
                    style = MaterialTheme.typography.bodySmall,
                    color = p.mutedInk
                )
            }
            IconButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("close_pairing_sheet_button")
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Tutup panel koneksi",
                    tint = p.mutedInk
                )
            }
        }

        AnimatedSunnyCompanionBanner(
            myName = profile.nickname.ifBlank { "Kamu" },
            partnerName = profile.partnerDraftName?.takeIf { it.isNotBlank() } ?: "Pasanganmu",
            isConnected = false
        )

        if (incomingApproval != null) {
            TactileCard(
                containerColor = p.mintSoft,
                borderColor = p.mint,
                shadowColor = p.mint.copy(alpha = 0.30f),
                cornerRadius = 24.dp
            ) {
                Surface(
                    shape = CircleShape,
                    color = p.card,
                    border = BorderStroke(1.dp, p.mint)
                ) {
                    Text(
                        text = "PERMINTAAN MASUK",
                        style = MaterialTheme.typography.labelMedium,
                        color = p.mintDeep,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "${incomingApproval.partnerName ?: "Pasanganmu"} ingin terhubung",
                    style = MaterialTheme.typography.titleLarge,
                    color = p.ink
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Bagikan peta, catatan, dan kabar aman berdua.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.mutedInk
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onDeclineInvite(incomingApproval.id) },
                        enabled = !isBusy,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, p.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("decline_pairing_button")
                    ) {
                        Text("Tolak", color = p.error)
                    }
                    BouncyButton(
                        onClick = { onApproveInvite(incomingApproval) },
                        enabled = !isBusy,
                        containerColor = p.mint,
                        lipColor = FreshMintDeep,
                        contentColor = CrispWhite,
                        height = 48.dp,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1.3f)
                            .testTag("approve_pairing_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Setujui", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        if (outgoingPending != null) {
            TactileCard(
                containerColor = p.sunnySoft,
                borderColor = p.sunny,
                shadowColor = p.sunny.copy(alpha = 0.35f),
                cornerRadius = 24.dp
            ) {
                Text(
                    text = "Menunggu ${outgoingPending.creatorName}",
                    style = MaterialTheme.typography.titleLarge,
                    color = p.ink
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Kode ${outgoingPending.id} telah dikirim.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = p.sunnyDeep
                )
                Spacer(modifier = Modifier.height(10.dp))
                OutlinedButton(
                    onClick = { onDeclineInvite(outgoingPending.id) },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.2.dp, p.sunnyDeep.copy(alpha = 0.4f)),
                    modifier = Modifier.testTag("withdraw_request_button")
                ) {
                    Text("Batalkan", color = p.sunnyDeep)
                }
            }
        }

        TactileCard(
            containerColor = p.card,
            borderColor = p.border,
            shadowColor = p.shadow,
            cornerRadius = 24.dp
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = p.tangerineSoft,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.QrCode2,
                        contentDescription = null,
                        tint = p.tangerine,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Kode Undangan",
                        style = MaterialTheme.typography.titleLarge,
                        color = p.ink
                    )
                    Text(
                        text = "Bagikan 6 karakter ini",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.mutedInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (openInvite != null) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = p.softButter,
                    border = BorderStroke(1.5.dp, p.tangerine.copy(alpha = 0.55f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.padding(vertical = 16.dp, horizontal = 12.dp)
                    ) {
                        Text(
                            text = openInvite.id.chunked(3).joinToString(" · "),
                            style = MaterialTheme.typography.displaySmall.copy(
                                fontFamily = JetBrainsMonoFamily,
                                letterSpacing = 4.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            color = p.tangerineDeep,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = if (copiedBanner) "Tersalin" else "Siap digunakan",
                            style = MaterialTheme.typography.bodySmall,
                            color = p.mutedInk
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        KangenQrCodeCard(
                            payload = "KANGEN:${openInvite.id}",
                            subtitle = "Pindai QR atau bagikan 6 karakter di atas"
                        )
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = {
                            val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cb.setPrimaryClip(ClipData.newPlainText("Kode KANGEN", openInvite.id))
                            copiedBanner = true
                        },
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.5.dp, p.border),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("copy_invite_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.ContentCopy,
                            contentDescription = "Salin",
                            tint = p.ink,
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Salin", color = p.ink)
                    }
                    BouncyButton(
                        onClick = {
                            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(
                                    Intent.EXTRA_TEXT,
                                    "Gabung di KANGEN dengan kode: ${openInvite.id}"
                                )
                            }
                            context.startActivity(Intent.createChooser(shareIntent, "Bagikan kode KANGEN"))
                        },
                        containerColor = p.tangerine,
                        lipColor = p.tangerinePressed,
                        contentColor = CrispWhite,
                        height = 48.dp,
                        cornerRadius = 16.dp,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("share_invite_code_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = "Bagikan",
                            modifier = Modifier.size(17.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Bagikan", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = { onCancelInvite(openInvite.id) },
                    enabled = !isBusy,
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Text("Nonaktifkan kode", color = p.mutedInk)
                }
            } else {
                BouncyButton(
                    onClick = onCreateInvite,
                    enabled = !isBusy,
                    containerColor = p.tangerine,
                    lipColor = p.tangerinePressed,
                    contentColor = CrispWhite,
                    height = 50.dp,
                    cornerRadius = 16.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("generate_invite_button")
                ) {
                    if (isBusy) {
                        KangenBouncingDots(
                            color = CrispWhite,
                            dotSize = 7.dp,
                            spacing = 5.dp
                        )
                    } else {
                        Text("Buat Kode", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }

        TactileCard(
            containerColor = p.card,
            borderColor = p.border,
            shadowColor = p.shadow,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(18.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    shape = CircleShape,
                    color = p.skySoft,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Link,
                        contentDescription = null,
                        tint = p.sky,
                        modifier = Modifier.padding(8.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        text = "Masukkan Kode",
                        style = MaterialTheme.typography.titleLarge,
                        color = p.ink
                    )
                    Text(
                        text = "Dari pasanganmu",
                        style = MaterialTheme.typography.bodySmall,
                        color = p.mutedInk
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = partnerCodeInput,
                onValueChange = { raw ->
                    partnerCodeInput = raw.uppercase().filter { it.isLetterOrDigit() }.take(6)
                },
                label = { Text("Kode 6 karakter") },
                placeholder = { Text("K7P4M9") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                colors = sunnyTextFieldColors(),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("partner_code_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            BouncyButton(
                onClick = { onRequestCode(partnerCodeInput) },
                enabled = !isBusy && partnerCodeInput.length == 6,
                containerColor = p.sky,
                lipColor = SkyDeep,
                contentColor = CrispWhite,
                height = 50.dp,
                cornerRadius = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("connect_partner_code_button")
            ) {
                Text("Hubungkan", style = MaterialTheme.typography.labelLarge)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))
    }
}
