// 檔案路徑：ui/screens/TripChatScreen.kt
package com.example.thelastone.ui.screens

// 🔽🔽 1. 合併 Imports：從你的版本加入 Time/Format 🔽🔽
import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.TipsAndUpdates
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
// 🔽🔽 2. 合併 Imports：從他的版本加入 ChoiceOption 和 Question 🔽🔽
import com.example.thelastone.data.model.ChoiceOption
import com.example.thelastone.data.model.Message
import com.example.thelastone.data.model.PlaceLite
import com.example.thelastone.data.model.SingleChoiceQuestion
import com.example.thelastone.data.model.Trip
import com.example.thelastone.ui.state.ErrorState
import com.example.thelastone.ui.state.LoadingState
import com.example.thelastone.utils.isAtBottom
import com.example.thelastone.utils.rememberKeyboardOpen
import com.example.thelastone.vm.ChatUiState
import com.example.thelastone.vm.TripChatViewModel
// 🔽🔽 3. 合併 Imports：從你的版本加入 Time/Format 🔽🔽
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
// 🔼🔼

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TripChatScreen(
    padding: PaddingValues,
    viewModel: TripChatViewModel = hiltViewModel()
) {
    val s by viewModel.state.collectAsState()

    when (val st = s) {
        is ChatUiState.Loading -> LoadingState(modifier = Modifier.fillMaxSize().padding(padding))
        is ChatUiState.Error   -> ErrorState(modifier = Modifier.fillMaxSize().padding(padding), message = st.message, onRetry = {})
        is ChatUiState.Data -> {
            if (st.showTripSheet) {
                // ✅ 這裡會呼叫*修正後*的 TripSheet (在檔案底部)
                TripSheet(trip = st.trip, onDismiss = { viewModel.toggleTripSheet(false) })
            }
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
            ) {
                // 訊息清單
                // ✅ 4. 使用「他的版本」的 MessagesList，保留所有聊天功能
                MessagesList(
                    modifier = Modifier.weight(1f),
                    messages = st.messages,
                    myId = st.myId,
                    onSelectSuggestion = viewModel::onSelectSuggestion,
                    onSelectQuestionOption = viewModel::onSelectQuestionOption, // 👈 他的功能
                    onButtonClick = viewModel::onButtonClick // 👈 他的功能
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 0.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    AssistChip(
                        onClick = { viewModel.analyze() },
                        enabled = !st.analyzing,
                        label = { Text(if (st.analyzing) "分析中…" else "分析") },
                        leadingIcon = { Icon(Icons.Default.TipsAndUpdates, null) }
                    )
                    AssistChip(
                        onClick = { viewModel.toggleTripSheet(true) },
                        label = { Text("行程") },
                        leadingIcon = { Icon(Icons.Default.CalendarMonth, null) }
                    )
                }

                // 輸入列 (兩個版本一樣)
                ChatInputBar(
                    value = st.input,
                    onValueChange = viewModel::updateInput,
                    onSend = viewModel::send,
                    modifier = Modifier
                        .imePadding()
                        .navigationBarsPadding()
                )
            }
        }
    }
}

// ✅ 5. 使用「他的版本」的 MessagesList，保留所有聊天功能
@Composable
private fun MessagesList(
    modifier: Modifier = Modifier,
    messages: List<Message>,
    myId: String,
    onSelectSuggestion: (PlaceLite) -> Unit,
    onSelectQuestionOption: (SingleChoiceQuestion, ChoiceOption) -> Unit, // 👈 他的功能
    onButtonClick: (String) -> Unit // 👈 他的功能
) {
    val listState = rememberLazyListState()
    val keyboardOpen by rememberKeyboardOpen()

    // 捲動邏輯 (兩個版本一樣)
    LaunchedEffect(Unit) {
        if (messages.isNotEmpty()) listState.scrollToItem(messages.lastIndex)
    }
    LaunchedEffect(messages.size, keyboardOpen) {
        if (messages.isNotEmpty() && listState.isAtBottom()) {
            listState.animateScrollToItem(messages.lastIndex)
        }
    }

    LazyColumn(
        state = listState,
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(messages, key = { it.id }) { msg ->
            val isAi = msg.isAi
            val isMine = !isAi && msg.sender.id == myId

            val bubbleColor =
                when {
                    isAi   -> MaterialTheme.colorScheme.surfaceVariant
                    isMine -> MaterialTheme.colorScheme.primaryContainer
                    else   -> MaterialTheme.colorScheme.surface
                }

            when {
                // --- Trip AI：使用「他的版本」，保留按鈕和題目卡 ---
                isAi -> {
                    Box(Modifier.fillMaxWidth()) {
                        Surface(
                            tonalElevation = 1.dp,
                            shape = MaterialTheme.shapes.medium,
                            color = bubbleColor,
                            modifier = Modifier
                                .align(Alignment.Center)
                                .widthIn(max = 560.dp)
                                .padding(horizontal = 0.dp)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                // 1. 顯示發送者名稱
                                Text(
                                    text = "Trip AI",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))

                                // 2. 顯示訊息文本 (msg.text)
                                Text(msg.text)

                                // 3. 渲染按鈕 (他的功能)
                                if (msg.buttons.isNullOrEmpty().not()) {
                                    Spacer(Modifier.height(12.dp))
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        msg.buttons!!.forEach { buttonDto ->
                                            Button(
                                                onClick = { onButtonClick(buttonDto.value) },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = MaterialTheme.shapes.small
                                            ) {
                                                Text(buttonDto.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                }

                                // 4. 渲染建議卡片 (兩個版本一樣)
                                val sug = msg.suggestions
                                if (!sug.isNullOrEmpty()) {
                                    Spacer(Modifier.height(8.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        sug.forEach { p ->
                                            SuggestionCard(place = p, onClick = { onSelectSuggestion(p) })
                                        }
                                    }
                                }

                                // 5. 渲染題目卡片 (他的功能)
                                val question = msg.singleChoiceQuestion
                                if (question != null) {
                                    Spacer(Modifier.height(8.dp))
                                    AiQuestionCard(
                                        question = question,
                                        onSelectOption = onSelectQuestionOption
                                    )
                                }
                            }
                        }
                    }
                }

                // --- 我自己 (兩個版本一樣) ---
                isMine -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End
                        ) {
                            Text(
                                text = "You",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.padding(end = 2.dp, bottom = 4.dp)
                            )
                            Surface(
                                tonalElevation = 0.dp,
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier
                                    .wrapContentWidth()
                                    .widthIn(max = 320.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(
                                        msg.text,
                                        textAlign = TextAlign.Start
                                    )
                                }
                            }
                        }
                    }
                }

                // --- 其他人 (兩個版本一樣) ---
                else -> {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Surface(
                            tonalElevation = 0.dp,
                            shape = MaterialTheme.shapes.medium,
                            color = bubbleColor,
                            modifier = Modifier
                                .wrapContentWidth()
                                .widthIn(max = 320.dp)
                        ) {
                            Column(Modifier.padding(12.dp)) {
                                Text(
                                    text = msg.sender.name,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(msg.text)
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SuggestionCard (兩個版本一樣) ---
@Composable
private fun SuggestionCard(
    place: PlaceLite,
    onClick: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.small,
        tonalElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
    ) {
        Row(
            Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(Modifier.weight(1f)) {
                Text(place.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                place.address?.let {
                    Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
            place.rating?.let {
                Text("★ $it", style = MaterialTheme.typography.labelMedium)
            }
        }
    }
}

// ✅ 6. 保留「他的版本」的 AiQuestionCard
@Composable
private fun AiQuestionCard(
    question: SingleChoiceQuestion,
    onSelectOption: (SingleChoiceQuestion, ChoiceOption) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        question.options.forEach { option ->
            Button(
                onClick = { onSelectOption(question, option) },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer
                )
            ) {
                Text(
                    option.label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Start
                )
            }
        }
    }
}

// --- ChatInputBar (兩個版本一樣) ---
@Composable
private fun ChatInputBar(
    value: String,
    onValueChange: (String) -> Unit,
    onSend: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 0.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = Modifier.weight(1f),
            placeholder = { Text("輸入訊息…") },
            singleLine = true
        )
        Button(onClick = onSend) { Text("送出") }
    }
}


// ✅ 7. ❗️❗️ 關鍵：使用「你的版本」中*修正過*的 TripSheet ❗️❗️
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TripSheet(
    trip: Trip?,
    onDismiss: () -> Unit
) {
    if (trip == null) return
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 8.dp)
                .navigationBarsPadding(), // 👈 確保底部有 padding
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(trip.name, style = MaterialTheme.typography.titleLarge)

            // ✅ 使用安全的 formatDateRange
            Text(
                formatDateRange(trip.startDate, trip.endDate), // 👈 使用安全函式
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(Modifier.height(8.dp))

            // ✅ 遍歷 day.slots 和 slot.places (新資料模型)
            trip.days.forEachIndexed { idx, day ->
                Text("Day ${idx + 1} - ${day.date}", style = MaterialTheme.typography.titleSmall)
                Column(Modifier.fillMaxWidth().padding(start = 8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {

                    // 遍歷 Slots
                    day.slots.forEach { slot ->
                        // 顯示 Slot 標題
                        Text(
                            text = "${slot.label} (${slot.window.joinToString(" - ")})",
                            style = MaterialTheme.typography.titleMedium.copy(
                                color = MaterialTheme.colorScheme.primary
                            )
                        )

                        // 遍歷 Places (Activities)
                        slot.places.forEach { act ->
                            // ✅ 使用 act.name (這修復了所有 'place', 'startTime', 'endTime' 錯誤)
                            Text(
                                text = "• ${act.name}", // 👈 顯示地點名稱
                                style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
            }
            Spacer(Modifier.height(12.dp))
        }
    }
}

// ✅ 8. ❗️❗️ 關鍵：加入「你的版本」的日期格式化函式 ❗️❗️
private fun formatDateRange(start: String?, end: String?): String {
    if (start.isNullOrBlank() || end.isNullOrBlank()) {
        return "未指定日期"
    }
    return try {
        val inFmt = DateTimeFormatter.ofPattern("yyyy-MM-dd")
        val outFmt = DateTimeFormatter.ofPattern("yyyy.MM.dd")
        val s = LocalDate.parse(start, inFmt).format(outFmt)
        val e = LocalDate.parse(end, inFmt).format(outFmt)
        "$s – $e"
    } catch (e: DateTimeParseException) {
        "$start – $end"
    }
}