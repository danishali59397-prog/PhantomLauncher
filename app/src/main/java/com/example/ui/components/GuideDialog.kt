package com.example.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.FeatureGuide
import com.example.ui.theme.PhantomBg
import com.example.ui.theme.PhantomCyan
import com.example.ui.theme.PhantomCyanDim
import com.example.ui.theme.PhantomSurface
import com.example.ui.theme.PhantomTextPrimary
import com.example.ui.theme.PhantomTextSecondary

/**
 * Accessible 48dp touch-target (i) button placed beside every feature title.
 */
@Composable
fun FeatureInfoButton(
    guide: FeatureGuide,
    onShowGuide: (FeatureGuide) -> Unit,
    modifier: Modifier = Modifier,
) {
    IconButton(
        onClick = { onShowGuide(guide) },
        modifier = modifier.testTag("info_btn_${guide.id}"),
    ) {
        Icon(
            imageVector = Icons.Outlined.Info,
            contentDescription = "How to use ${guide.title}",
            tint = PhantomCyan.copy(alpha = 0.85f),
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
fun FeatureGuideDialog(
    guide: FeatureGuide,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = PhantomSurface,
        shape = RoundedCornerShape(24.dp),
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = PhantomCyan,
                    modifier = Modifier.size(22.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = guide.title,
                    style = MaterialTheme.typography.titleLarge,
                    color = PhantomTextPrimary,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(PhantomCyanDim.copy(alpha = 0.65f))
                        .border(1.dp, PhantomCyan.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                ) {
                    Text(
                        text = "WHAT IT DOES",
                        style = MaterialTheme.typography.labelMedium,
                        color = PhantomCyan,
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = guide.whatItDoes,
                        style = MaterialTheme.typography.bodyMedium,
                        color = PhantomTextPrimary,
                    )
                }

                Text(
                    text = "HOW TO USE",
                    style = MaterialTheme.typography.labelMedium,
                    color = PhantomCyan,
                )

                guide.steps.forEachIndexed { index, step ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(PhantomCyanDim),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "${index + 1}",
                                style = MaterialTheme.typography.labelMedium,
                                color = PhantomCyan,
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = step,
                            style = MaterialTheme.typography.bodyMedium,
                            color = PhantomTextSecondary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(
                    containerColor = PhantomCyan,
                    contentColor = PhantomBg,
                ),
                modifier = Modifier.testTag("guide_dialog_got_it_btn"),
            ) {
                Text("Got it")
            }
        },
    )
}
