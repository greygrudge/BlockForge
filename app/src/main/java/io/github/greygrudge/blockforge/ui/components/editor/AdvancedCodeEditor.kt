package io.github.greygrudge.blockforge.ui.components.editor

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.FindReplace
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Search
import io.github.greygrudge.blockforge.designsystem.components.CodeSyntaxHighlighter
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeColors
import io.github.greygrudge.blockforge.designsystem.theme.LocalBlockForgeMonoFontFamily
import io.github.greygrudge.blockforge.ui.components.AppAlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.isImeVisible
import androidx.compose.ui.platform.LocalDensity
import androidx.activity.compose.BackHandler
import io.github.greygrudge.blockforge.model.FileEntry
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AdvancedCodeEditor(
    file: FileEntry,
    initialContent: String,
    onSave: suspend (String) -> Boolean,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colorScheme = MaterialTheme.colorScheme
    val extended = LocalBlockForgeColors.current
    val monoFont = LocalBlockForgeMonoFontFamily.current
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    var textFieldValue by remember { mutableStateOf(TextFieldValue(initialContent)) }
    var initialLoadedContent by remember { mutableStateOf(initialContent) }

    val hasUnsavedChanges by remember {
        derivedStateOf { textFieldValue.text != initialLoadedContent }
    }

    // Undo / Redo stacks
    val undoStack = remember { mutableStateListOf<String>() }
    val redoStack = remember { mutableStateListOf<String>() }
    var lastRecordedText by remember { mutableStateOf(initialContent) }

    // Search and replace states
    var isSearchOpen by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    var replaceQuery by remember { mutableStateOf("") }
    var currentMatchIndex by remember { mutableIntStateOf(0) }

    // Saving states
    var isSaving by remember { mutableStateOf(false) }
    var saveStatusMessage by remember { mutableStateOf<String?>(null) }
    var showUnsavedDialog by remember { mutableStateOf(false) }

    // Synchronized scroll states
    val verticalScrollState = rememberScrollState()
    val horizontalScrollState = rememberScrollState()

    // IME / Keyboard visibility
    val isImeVisible = WindowInsets.isImeVisible

    fun getLineAndColumn(text: String, charOffset: Int): Pair<Int, Int> {
        if (charOffset <= 0 || text.isEmpty()) return Pair(0, 0)
        val safeOffset = charOffset.coerceIn(0, text.length)
        var line = 0
        var lastNewline = -1
        for (i in 0 until safeOffset) {
            if (text[i] == '\n') {
                line++
                lastNewline = i
            }
        }
        val col = safeOffset - (lastNewline + 1)
        return Pair(line, col)
    }

    val (cursorLine, cursorCol) = remember(textFieldValue.text, textFieldValue.selection) {
        getLineAndColumn(textFieldValue.text, textFieldValue.selection.min)
    }

    // Auto-scroll when keyboard opens to ensure tapped text is visible in upper portion of viewport
    LaunchedEffect(isImeVisible) {
        if (isImeVisible) {
            delay(100) // Allow IME resize animation to settle
            val lineHeightPx = with(density) { 20.sp.toPx() }
            val topPaddingPx = with(density) { 8.dp.toPx() }
            val lineTopY = topPaddingPx + cursorLine * lineHeightPx
            val viewportH = verticalScrollState.viewportSize
            if (viewportH > 0) {
                val targetScroll = (lineTopY - (viewportH / 3f))
                    .coerceIn(0f, verticalScrollState.maxValue.toFloat())
                    .toInt()
                verticalScrollState.animateScrollTo(targetScroll)
            }
        }
    }

    // Auto-scroll when cursor line changes (user clicks text or types) outside current viewport
    LaunchedEffect(cursorLine) {
        val lineHeightPx = with(density) { 20.sp.toPx() }
        val topPaddingPx = with(density) { 8.dp.toPx() }
        val lineTopY = topPaddingPx + cursorLine * lineHeightPx
        val lineBottomY = lineTopY + lineHeightPx
        val currentScroll = verticalScrollState.value
        val viewportH = verticalScrollState.viewportSize

        if (viewportH > 0) {
            val bufferPx = with(density) { 32.dp.toPx() }
            if (lineTopY < currentScroll + bufferPx || lineBottomY > currentScroll + viewportH - bufferPx) {
                val targetScroll = (lineTopY - (viewportH / 3f))
                    .coerceIn(0f, verticalScrollState.maxValue.toFloat())
                    .toInt()
                verticalScrollState.animateScrollTo(targetScroll)
            }
        }
    }

    fun pushHistory(newText: String) {
        if (newText != lastRecordedText) {
            undoStack.add(lastRecordedText)
            redoStack.clear()
            lastRecordedText = newText
            if (undoStack.size > 50) {
                undoStack.removeAt(0)
            }
        }
    }

    fun undo() {
        if (undoStack.isNotEmpty()) {
            val prev = undoStack.removeAt(undoStack.size - 1)
            redoStack.add(textFieldValue.text)
            lastRecordedText = prev
            textFieldValue = TextFieldValue(prev)
        }
    }

    fun redo() {
        if (redoStack.isNotEmpty()) {
            val next = redoStack.removeAt(redoStack.size - 1)
            undoStack.add(textFieldValue.text)
            lastRecordedText = next
            textFieldValue = TextFieldValue(next)
        }
    }

    fun handleBack() {
        if (hasUnsavedChanges) {
            showUnsavedDialog = true
        } else {
            onClose()
        }
    }

    BackHandler(onBack = { handleBack() })

    // Find all matches
    val searchMatches = remember(searchQuery, textFieldValue.text) {
        if (searchQuery.isBlank()) emptyList()
        else {
            val matches = mutableListOf<IntRange>()
            var index = textFieldValue.text.indexOf(searchQuery, ignoreCase = true)
            while (index >= 0) {
                matches.add(index until index + searchQuery.length)
                index = textFieldValue.text.indexOf(searchQuery, index + 1, ignoreCase = true)
            }
            matches
        }
    }

    if (searchMatches.isNotEmpty() && currentMatchIndex >= searchMatches.size) {
        currentMatchIndex = 0
    }

    // Auto-scroll to search match when currentMatchIndex changes
    LaunchedEffect(currentMatchIndex, searchMatches) {
        if (searchMatches.isNotEmpty() && currentMatchIndex in searchMatches.indices) {
            val matchOffset = searchMatches[currentMatchIndex].first
            val (matchLine, _) = getLineAndColumn(textFieldValue.text, matchOffset)
            val lineHeightPx = with(density) { 20.sp.toPx() }
            val topPaddingPx = with(density) { 8.dp.toPx() }
            val lineTopY = topPaddingPx + matchLine * lineHeightPx
            val viewportH = verticalScrollState.viewportSize
            if (viewportH > 0) {
                val targetScroll = (lineTopY - (viewportH / 3f))
                    .coerceIn(0f, verticalScrollState.maxValue.toFloat())
                    .toInt()
                verticalScrollState.animateScrollTo(targetScroll)
            }
        }
    }

    // Custom Visual Transformation for Syntax Highlighting & Search Highlighting
    val syntaxTransformation = remember(file.extension, searchQuery, currentMatchIndex) {
        VisualTransformation { original ->
            val finalAnnotated = CodeSyntaxHighlighter.highlightWithSearch(
                text = original.text,
                extension = file.extension,
                searchQuery = searchQuery,
                currentMatchIndex = currentMatchIndex
            )
            TransformedText(finalAnnotated, OffsetMapping.Identity)
        }
    }

    // Line Count Calculation
    val lineCount by remember(textFieldValue.text) {
        derivedStateOf {
            textFieldValue.text.count { it == '\n' } + 1
        }
    }

    if (showUnsavedDialog) {
        AppAlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("Unsaved Changes", fontWeight = FontWeight.Bold, color = colorScheme.onSurface) },
            text = {
                Text(
                    "You have unsaved changes in ${file.name}. Do you want to discard them?",
                    color = colorScheme.onSurfaceVariant
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showUnsavedDialog = false
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = colorScheme.error),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Discard", color = colorScheme.onError, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showUnsavedDialog = false }) {
                    Text("Cancel", color = colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = file.name,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.onSurface
                            )
                            if (hasUnsavedChanges) {
                                Spacer(modifier = Modifier.width(6.dp))
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .background(extended.warning, CircleShape)
                                )
                            }
                        }
                        Text(
                            text = file.relativePath,
                            style = MaterialTheme.typography.bodySmall,
                            color = colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp
                        )
                    }
                },
                navigationIcon = {
                    IconButton(onClick = { handleBack() }) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = colorScheme.onSurface
                        )
                    }
                },
                actions = {
                    // Find & Replace Toggle
                    IconButton(onClick = { isSearchOpen = !isSearchOpen }) {
                        Icon(
                            if (isSearchOpen) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = "Search",
                            tint = if (isSearchOpen) colorScheme.primary else colorScheme.onSurface
                        )
                    }

                    // Save Button
                    Button(
                        onClick = {
                            scope.launch {
                                isSaving = true
                                val success = onSave(textFieldValue.text)
                                isSaving = false
                                if (success) {
                                    initialLoadedContent = textFieldValue.text
                                    saveStatusMessage = "Saved successfully"
                                } else {
                                    saveStatusMessage = "Failed to save file"
                                }
                                delay(2500)
                                saveStatusMessage = null
                            }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primary),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.padding(end = 8.dp)
                    ) {
                        if (isSaving) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), color = colorScheme.onPrimary)
                        } else {
                            Icon(Icons.Default.Save, contentDescription = null, tint = colorScheme.onPrimary, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Save", color = colorScheme.onPrimary, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = colorScheme.surface)
            )
        },
        bottomBar = {
            // Status bar footer
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Ln ${cursorLine + 1}, Col ${cursorCol + 1}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = colorScheme.primary
                        )
                        Text(
                            text = "Lines: $lineCount",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Chars: ${textFieldValue.text.length}",
                            fontFamily = FontFamily.Monospace,
                            fontSize = 11.sp,
                            color = colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (saveStatusMessage != null) {
                            Text(
                                text = saveStatusMessage ?: "",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (saveStatusMessage?.contains("Failed") == true) colorScheme.error else colorScheme.primary
                            )
                        } else {
                            Text(
                                text = file.extension.uppercase().ifBlank { "TEXT" },
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = colorScheme.primary
                            )
                            Text(
                                text = "UTF-8",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 11.sp,
                                color = colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        },
        containerColor = colorScheme.surface,
        modifier = modifier.imePadding()
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Search & Replace Bar
            AnimatedVisibility(
                visible = isSearchOpen,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut()
            ) {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        // Find Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = {
                                    searchQuery = it
                                    currentMatchIndex = 0
                                },
                                placeholder = { Text("Find in file...", fontSize = 13.sp, color = colorScheme.onSurfaceVariant) },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null, tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                },
                                trailingIcon = {
                                    if (searchQuery.isNotEmpty()) {
                                        Text(
                                            text = if (searchMatches.isEmpty()) "0 of 0" else "${currentMatchIndex + 1} of ${searchMatches.size}",
                                            fontSize = 11.sp,
                                            fontFamily = FontFamily.Monospace,
                                            color = if (searchMatches.isEmpty()) colorScheme.error else extended.warning,
                                            modifier = Modifier.padding(end = 8.dp)
                                        )
                                    }
                                },
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = colorScheme.onSurface),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colorScheme.primary,
                                    unfocusedBorderColor = colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            IconButton(
                                onClick = {
                                    if (searchMatches.isNotEmpty()) {
                                        currentMatchIndex = if (currentMatchIndex > 0) currentMatchIndex - 1 else searchMatches.size - 1
                                    }
                                },
                                enabled = searchMatches.isNotEmpty()
                            ) {
                                Icon(Icons.Default.KeyboardArrowUp, contentDescription = "Previous Match", tint = colorScheme.onSurface)
                            }

                            IconButton(
                                onClick = {
                                    if (searchMatches.isNotEmpty()) {
                                        currentMatchIndex = if (currentMatchIndex < searchMatches.size - 1) currentMatchIndex + 1 else 0
                                    }
                                },
                                enabled = searchMatches.isNotEmpty()
                            ) {
                                Icon(Icons.Default.KeyboardArrowDown, contentDescription = "Next Match", tint = colorScheme.onSurface)
                            }
                        }

                        // Replace Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = replaceQuery,
                                onValueChange = { replaceQuery = it },
                                placeholder = { Text("Replace with...", fontSize = 13.sp, color = colorScheme.onSurfaceVariant) },
                                leadingIcon = {
                                    Icon(Icons.Default.FindReplace, contentDescription = null, tint = colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                },
                                textStyle = TextStyle(fontFamily = FontFamily.Monospace, fontSize = 13.sp, color = colorScheme.onSurface),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = colorScheme.primary,
                                    unfocusedBorderColor = colorScheme.outlineVariant
                                ),
                                modifier = Modifier.weight(1f)
                            )

                            Button(
                                onClick = {
                                    if (searchMatches.isNotEmpty() && currentMatchIndex in searchMatches.indices) {
                                        val match = searchMatches[currentMatchIndex]
                                        val newText = textFieldValue.text.replaceRange(match, replaceQuery)
                                        pushHistory(newText)
                                        textFieldValue = TextFieldValue(newText)
                                    }
                                },
                                enabled = searchMatches.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.secondaryContainer),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("Replace", fontSize = 12.sp, color = colorScheme.onSecondaryContainer)
                            }

                            Button(
                                onClick = {
                                    if (searchQuery.isNotEmpty()) {
                                        val newText = textFieldValue.text.replace(searchQuery, replaceQuery, ignoreCase = true)
                                        pushHistory(newText)
                                        textFieldValue = TextFieldValue(newText)
                                    }
                                },
                                enabled = searchMatches.isNotEmpty(),
                                colors = ButtonDefaults.buttonColors(containerColor = colorScheme.primaryContainer),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text("All", fontSize = 12.sp, color = colorScheme.onPrimaryContainer)
                            }
                        }
                    }
                }
            }

            // Editor Canvas with Line Numbers Gutter
            Surface(
                shape = RoundedCornerShape(0.dp),
                color = extended.terminalSurface,
                border = null,
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(verticalScrollState)
                ) {
                    // Line numbers gutter
                    Column(
                        modifier = Modifier
                            .background(colorScheme.surfaceContainerLow)
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        for (i in 1..lineCount) {
                            Text(
                                text = "$i",
                                fontFamily = monoFont,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = colorScheme.outline
                            )
                        }
                    }

                    // Vertical divider line
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .background(colorScheme.outlineVariant.copy(alpha = 0.4f))
                    )

                    // Code text editing area
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .horizontalScroll(horizontalScrollState)
                            .padding(horizontal = 12.dp, vertical = 8.dp)
                    ) {
                        BasicTextField(
                            value = textFieldValue,
                            onValueChange = {
                                pushHistory(it.text)
                                textFieldValue = it
                            },
                            visualTransformation = syntaxTransformation,
                            textStyle = TextStyle(
                                fontFamily = monoFont,
                                fontSize = 13.sp,
                                lineHeight = 20.sp,
                                color = extended.terminalOnSurface
                            ),
                            cursorBrush = SolidColor(colorScheme.primary),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        }
    }
}
