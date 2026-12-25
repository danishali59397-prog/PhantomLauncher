package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Calculate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.data.SmartMathParser
import com.example.ui.theme.PhantomBorder
import com.example.ui.theme.PhantomCyan
import com.example.ui.theme.PhantomCyanDim
import com.example.ui.theme.PhantomSurface
import com.example.ui.theme.PhantomTextMuted
import com.example.ui.theme.PhantomTextPrimary

/**
 * Isolated Smart Command Search Bar:
 * - Instant offline math calculator (+, -, *, /, %, parentheses) with tap-to-copy result pill
 * - Smart secret code interception (default #786#) for Hidden Vault
 * - Holds its own text state so typing never recomposes Home clock or unselected tiles
 */
@Composable
fun QuickSearchBar(
    secretCode: String,
    placeholder: String = "Search apps or do math…",
    initialQuery: String = "",
    onQueryChange: (String) -> Unit,
    onSecretCodeEntered: () -> Unit,
    onSearchAction: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var query by remember(initialQuery) { mutableStateOf(initialQuery) }
    var copiedBanner by remember { mutableStateOf(false) }

    val mathResult by remember {
        derivedStateOf { SmartMathParser.tryEvaluate(query) }
    }

    val shape = RoundedCornerShape(26.dp)

    Column(modifier = modifier) {
        val result = mathResult
        if (result != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(PhantomCyanDim)
                    .border(1.dp, PhantomCyan.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
                    .clickable {
                        val cm = context.getSystemService(ClipboardManager::class.java)
                        cm?.setPrimaryClip(ClipData.newPlainText("Math result", result))
                        copiedBanner = true
                    }
                    .padding(horizontal = 14.dp, vertical = 10.dp)
                    .testTag("search_math_result_pill"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Rounded.Calculate,
                    contentDescription = null,
                    tint = PhantomCyan,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "= $result",
                    style = MaterialTheme.typography.titleMedium,
                    color = PhantomTextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Icon(
                    imageVector = Icons.Rounded.ContentCopy,
                    contentDescription = "Copy answer",
                    tint = PhantomCyan,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(4.dp))
                Text(
                    text = if (copiedBanner) "Copied" else "Tap to copy",
                    style = MaterialTheme.typography.labelMedium,
                    color = PhantomCyan,
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp)
                .clip(shape)
                .background(PhantomSurface.copy(alpha = 0.90f))
                .border(1.dp, PhantomBorder, shape)
                .padding(start = 16.dp, end = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = "Search",
                tint = PhantomCyan.copy(alpha = 0.85f),
                modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier.weight(1f),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = placeholder,
                        style = MaterialTheme.typography.bodyLarge,
                        color = PhantomTextMuted,
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = { next ->
                        copiedBanner = false
                        if (secretCode.isNotBlank() && next.trim() == secretCode.trim()) {
                            query = ""
                            onQueryChange("")
                            onSecretCodeEntered()
                        } else {
                            query = next
                            onQueryChange(next)
                        }
                    },
                    singleLine = true,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(color = PhantomTextPrimary),
                    cursorBrush = SolidColor(PhantomCyan),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(
                        onSearch = {
                            if (secretCode.isNotBlank() && query.trim() == secretCode.trim()) {
                                query = ""
                                onQueryChange("")
                                onSecretCodeEntered()
                            } else {
                                onSearchAction(query)
                            }
                        },
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("quick_search_input"),
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = {
                        query = ""
                        copiedBanner = false
                        onQueryChange("")
                    },
                    modifier = Modifier.testTag("clear_search_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = PhantomTextMuted,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(0.dp))
    }
}
