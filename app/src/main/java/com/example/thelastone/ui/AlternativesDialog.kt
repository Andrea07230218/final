package com.example.thelastone.ui

import androidx.compose.foundation.layout.aspectRatio // 👈 確保這行存在
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.compose.SubcomposeAsyncImageContent
import com.example.thelastone.data.model.Alternative
import com.example.thelastone.data.model.PlaceLite
import com.example.thelastone.ui.screens.comp.placedetaildialog.PlaceDetailDialogHost
import com.example.thelastone.ui.screens.comp.placedetaildialog.comp.PlaceActionMode

// 轉換函式 (保持不變)
private fun Alternative.toPlaceLite(): PlaceLite = PlaceLite(
    placeId = placeId,
    name = name,
    lat = lat,
    lng = lng,
    address = address,
    rating = rating,
    userRatingsTotal = userRatingsTotal,
    photoUrl = photoUrl,
    openingHours = emptyList(),
    openNow = null,
    openStatusText = openStatusText
)

@Composable
fun AlternativesDialog(
    alts: List<Alternative>,
    onDismiss: () -> Unit,
    onPick: (Alternative) -> Unit,
    onSeeMore: () -> Unit
) {
    var preview by remember { mutableStateOf<Alternative?>(null) }

    // 🔽 1. 新增狀態：紀錄目前顯示到第幾個 (index)
    var startIndex by remember { mutableIntStateOf(0) }

    // 🔽 2. 計算目前要顯示的那 3 個
    val currentBatch = remember(alts, startIndex) {
        // 從 alts 列表中，跳過 startIndex，取接下來的 3 個
        alts.drop(startIndex).take(3)
    }

    // 🔽 3. 判斷按鈕狀態
    val hasLocalMore = (startIndex + 3) < alts.size // 本地還有更多沒顯示的嗎？
    val canFetchMore = alts.size < 20               // Google API 上限 20，還沒滿就可以抓

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("更換行程") },
        text = {
            // 使用 BoxWithConstraints 計算正方形尺寸
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val hSpacing = 12.dp
                val vSpacing = 12.dp
                // 計算單格寬度
                val side = (this.maxWidth - hSpacing) / 2
                // 計算總高度 (2行 + 間距)
                val gridHeight = side * 2 + vSpacing

                LazyVerticalGrid(
                    columns = GridCells.Fixed(2),
                    verticalArrangement = Arrangement.spacedBy(vSpacing),
                    horizontalArrangement = Arrangement.spacedBy(hSpacing),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(gridHeight), // 固定高度，剛好顯示 2x2
                    userScrollEnabled = false // 禁用滾動，因為我們用按鈕翻頁
                ) {
                    // 顯示目前的 3 個
                    items(currentBatch) { a ->
                        AltSquareCard(alt = a, onClick = { preview = a })
                    }

                    // 第 4 格：控制按鈕
                    item {
                        SeeMoreSquareCard(
                            text = when {
                                hasLocalMore -> "換下一組"
                                canFetchMore -> "載入更多..."
                                else -> "回到第一組"
                            },
                            onClick = {
                                when {
                                    hasLocalMore -> {
                                        // 本地還有資料，翻到下一頁
                                        startIndex += 3
                                    }
                                    canFetchMore -> {
                                        // 本地沒資料了，呼叫後端載入更多
                                        onSeeMore()
                                    }
                                    else -> {
                                        // 資料到底了 (20筆)，回到開頭循環顯示
                                        startIndex = 0
                                    }
                                }
                            }
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = { TextButton(onClick = onDismiss) { Text("取消") } }
    )

    // 點卡片後開啟細節 (保持不變)
    if (preview != null) {
        PlaceDetailDialogHost(
            place = preview!!.toPlaceLite(),
            mode = PlaceActionMode.REPLACE_IN_ITINERARY,
            onDismiss = { preview = null },
            onConfirmRight = {
                onPick(preview!!)
                preview = null
                onDismiss()
            }
        )
    }
}

/** 單一替代方案：正方形卡片 (修正 aspectRatio) */
@Composable
private fun AltSquareCard(
    alt: Alternative,
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f) // ✅ 修正：移除冗餘路徑
    ) {
        Column(Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                if (alt.photoUrl != null) {
                    SubcomposeAsyncImage(
                        model = alt.photoUrl,
                        contentDescription = null,
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    ) {
                        val state = painter.state
                        if (state is coil.compose.AsyncImagePainter.State.Loading) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator()
                            }
                        } else {
                            SubcomposeAsyncImageContent()
                        }
                    }
                } else {
                    Box(
                        Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            "No Photo",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            Text(
                text = alt.name,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .padding(horizontal = 12.dp, vertical = 8.dp)
                    .fillMaxWidth()
            )
        }
    }
}

/** 右下角按鈕卡片 (修正 aspectRatio) */
@Composable
private fun SeeMoreSquareCard(
    text: String, // 👈 傳入顯示文字
    onClick: () -> Unit
) {
    ElevatedCard(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1f) // ✅ 修正：移除冗餘路徑
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}