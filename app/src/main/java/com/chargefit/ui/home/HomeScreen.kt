package com.chargefit.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.LaunchedEffect

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.chargefit.domain.model.Car
import com.chargefit.domain.model.CarIconType
import com.chargefit.R
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    var showCarPicker by remember { mutableStateOf(false) }
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { 
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.Bold
                        )
                    ) 
                },
                actions = {
                    uiState.selectedCar?.let { car ->
                        Surface(
                            modifier = Modifier
                                .padding(end = 12.dp)
                                .clickable { showCarPicker = true },
                            // 与 Header 的文字颜色体系一致，保证浅色背景下可读
                            color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.12f),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = if (car.iconType == CarIconType.TESLA)
                                        Icons.Default.ElectricCar else Icons.Default.DirectionsCar,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = car.name,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Icon(
                                    imageVector = Icons.Default.ArrowDropDown,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    titleContentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ),
                windowInsets = WindowInsets(0, 0, 0, 0)
            )
        }
    ) { padding ->
        if (uiState.isLoading) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else if (uiState.cars.isEmpty()) {
            EmptyCarView(modifier = Modifier.padding(padding))
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 当前电量卡片 - 更现代的设计
                BatteryCard(
                    currentPercent = uiState.currentPercent,
                    onPercentChange = viewModel::updateCurrentPercent
                )

                // 时间选择卡片
                TimeCard(
                    startTime = uiState.startTime,
                    endTime = uiState.endTime,
                    useCustomStartTime = uiState.useCustomStartTime,
                    onStartTimeClick = { showStartTimePicker = true },
                    onEndTimeClick = { showEndTimePicker = true },
                    onToggleCustomTime = viewModel::setUseCustomStartTime
                )

                // 时间警告
                if (uiState.showTimeWarning) {
                    TimeWarningCard()
                }

                // 计算结果卡片
                ResultCard(result = uiState.chargingResult ?: createEmptyResult())

                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    if (showCarPicker) {
        CarPickerDialog(
            cars = uiState.cars,
            selectedCar = uiState.selectedCar,
            onCarSelected = {
                viewModel.selectCar(it)
                showCarPicker = false
            },
            onDismiss = { showCarPicker = false }
        )
    }

    if (showStartTimePicker) {
        TimePickerWithDateDialog(
            initialDateTime = uiState.startTime,
            onDateTimeSelected = {
                viewModel.updateStartTime(it)
                showStartTimePicker = false
            },
            onDismiss = { showStartTimePicker = false },
            title = "开始充电"
        )
    }

    if (showEndTimePicker) {
        TimePickerWithDateDialog(
            initialDateTime = uiState.endTime,
            onDateTimeSelected = {
                viewModel.updateEndTime(it)
                showEndTimePicker = false
            },
            onDismiss = { showEndTimePicker = false },
            title = "结束充电"
        )
    }
}

@Composable
private fun EmptyCarView(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Icon(
                imageVector = Icons.Default.DirectionsCar,
                contentDescription = null,
                modifier = Modifier.size(64.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Text(
                text = "请先添加车辆",
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = "点击底部「车辆」标签添加您的电动车",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun BatteryCard(
    currentPercent: Int,
    onPercentChange: (Int) -> Unit
) {
    val minPercent = 10
    val maxPercent = 90
    val clampedPercent = currentPercent.coerceIn(minPercent, maxPercent)

    // 拖动时用本地 Float 状态避免 toInt 回写导致“抽动”
    var sliderValue by remember { mutableFloatStateOf(clampedPercent.toFloat()) }
    var lastSentPercent by remember { mutableIntStateOf(clampedPercent) }
    LaunchedEffect(clampedPercent) {
        // 外部状态变化时同步滑块位置（例如选择车辆/恢复配置）
        sliderValue = clampedPercent.toFloat()
        lastSentPercent = clampedPercent
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp)
        ) {
            // 标题行 + 小徽章（避免大号数字占高度）
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "当前电量",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Surface(
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        // 拖动时实时刷新百分比显示
                        text = "${sliderValue.toInt().coerceIn(minPercent, maxPercent)}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // 滑块 - 更长的可滑动区域
            Box(
                modifier = Modifier.fillMaxWidth()
            ) {
                Slider(
                    value = sliderValue,
                    onValueChange = {
                        sliderValue = it.coerceIn(minPercent.toFloat(), maxPercent.toFloat())
                        val rounded = sliderValue.toInt().coerceIn(minPercent, maxPercent)
                        // 只在百分比整数发生变化时回写，既实时又不会疯狂重组
                        if (rounded != lastSentPercent) {
                            lastSentPercent = rounded
                            onPercentChange(rounded)
                        }
                    },
                    onValueChangeFinished = {
                        // 松手再确保一次最终值落盘
                        val rounded = sliderValue.toInt().coerceIn(minPercent, maxPercent)
                        if (rounded != lastSentPercent) {
                            lastSentPercent = rounded
                            onPercentChange(rounded)
                        }
                    },
                    valueRange = minPercent.toFloat()..maxPercent.toFloat(),
                    steps = (maxPercent - minPercent - 1),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(36.dp),
                    colors = SliderDefaults.colors(
                        thumbColor = MaterialTheme.colorScheme.primary,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)
                    )
                )
            }

            // 刻度标记
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                listOf(10, 30, 50, 70, 90).forEach { mark ->
                    Text(
                        text = "$mark%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }
    }
}

@Composable
private fun TimeCard(
    startTime: LocalDateTime,
    endTime: LocalDateTime,
    useCustomStartTime: Boolean,
    onStartTimeClick: () -> Unit,
    onEndTimeClick: () -> Unit,
    onToggleCustomTime: (Boolean) -> Unit
) {
    val today = LocalDate.now()
    val tomorrow = today.plusDays(1)
    
    fun formatDateTime(dateTime: LocalDateTime): String {
        val dateText = when (dateTime.toLocalDate()) {
            today -> "今天"
            tomorrow -> "明天"
            else -> ""
        }
        val timeText = String.format("%02d:%02d", dateTime.hour, dateTime.minute)
        return "$dateText $timeText"
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            // 开始时间
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                // 图标
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            MaterialTheme.colorScheme.primary.copy(alpha = 0.1f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.PlayArrow,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clickable(enabled = useCustomStartTime) { onStartTimeClick() }
                ) {
                    Text(
                        text = "开始充电",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text(
                            text = if (useCustomStartTime) formatDateTime(startTime) else "现在",
                            style = if (useCustomStartTime) {
                                MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            } else {
                                MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                            },
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    FilterChip(
                        selected = !useCustomStartTime,
                        onClick = { onToggleCustomTime(false) },
                        label = { Text("现在") }
                    )
                    FilterChip(
                        selected = useCustomStartTime,
                        onClick = {
                            if (!useCustomStartTime) onToggleCustomTime(true)
                            onStartTimeClick()
                        },
                        label = { Text("自定义") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    )
                }
            }
            
            // 分隔线
            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )
            Spacer(modifier = Modifier.height(12.dp))
            
            // 结束时间
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onEndTimeClick() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(
                            MaterialTheme.colorScheme.secondary.copy(alpha = 0.1f),
                            CircleShape
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Stop,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(24.dp)
                    )
                }
                
                Spacer(modifier = Modifier.width(16.dp))
                
                Column(
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = "结束充电",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = formatDateTime(endTime),
                        style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.SemiBold
                            ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                
                Icon(
                    imageVector = Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                )
            }
        }
    }
}

@Composable
private fun TimeWarningCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Default.Warning,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(24.dp)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = "结束时间早于开始时间，请调整",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer
            )
        }
    }
}

@Composable
private fun createEmptyResult(): com.chargefit.domain.model.ChargingResult {
    return com.chargefit.domain.model.ChargingResult(
        recommendedCurrent = 0,
        recommendedPowerKw = 0.0f,
        estimatedChargingMinutes = 0,
        estimatedFullChargeTime = "--:--",
        message = "请选择车辆以查看充电建议",
        isFeasible = false,
        requiredCurrent = 0,
        requiredPowerKw = 0.0f
    )
}

@Composable
private fun ResultCard(result: com.chargefit.domain.model.ChargingResult) {
    val hasValidData = result.recommendedCurrent > 0
    
    val containerColor = when {
        !hasValidData -> MaterialTheme.colorScheme.surface
        result.isFeasible -> MaterialTheme.colorScheme.primaryContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }

    val contentColor = when {
        !hasValidData -> MaterialTheme.colorScheme.onSurface
        result.isFeasible -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onErrorContainer
    }
    
    val currentText = if (hasValidData) "${result.recommendedCurrent}" else "-"
    val powerText = if (hasValidData) "${String.format("%.1f", result.recommendedPowerKw)} kW" else "-"
    val durationText = if (hasValidData) {
        val hours = result.estimatedChargingMinutes / 60
        val mins = result.estimatedChargingMinutes % 60
        if (hours > 0) "${hours}h ${mins}m" else "${mins}m"
    } else "-"
    val fullTimeText = if (hasValidData) result.estimatedFullChargeTime else "-"

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        elevation = CardDefaults.cardElevation(defaultElevation = if (hasValidData) 2.dp else 0.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 推荐电流（大字体）
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = currentText,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontSize = 72.sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = contentColor
                )
                if (hasValidData) {
                    Text(
                        text = "A",
                        style = MaterialTheme.typography.headlineMedium.copy(
                            fontWeight = FontWeight.Medium
                        ),
                        color = contentColor,
                        modifier = Modifier.padding(start = 4.dp, bottom = 12.dp)
                    )
                }
            }

            // 功率显示
            Text(
                text = if (hasValidData) "约 $powerText" else powerText,
                style = MaterialTheme.typography.titleLarge,
                color = contentColor.copy(alpha = 0.8f)
            )

            Spacer(modifier = Modifier.height(20.dp))
            HorizontalDivider(
                color = contentColor.copy(alpha = 0.2f),
                thickness = 1.dp
            )
            Spacer(modifier = Modifier.height(20.dp))

            // 详细信息
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                InfoItem(
                    value = durationText,
                    label = "充电时长",
                    contentColor = contentColor
                )
                
                Box(
                    modifier = Modifier
                        .width(1.dp)
                        .height(40.dp)
                        .background(contentColor.copy(alpha = 0.2f))
                )
                
                InfoItem(
                    value = fullTimeText,
                    label = "预计充满",
                    contentColor = contentColor
                )
            }

            if (hasValidData) {
                Spacer(modifier = Modifier.height(16.dp))
                
                // 提示信息
                Surface(
                    color = contentColor.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = result.message,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                        color = contentColor,
                        textAlign = TextAlign.Center
                    )
                }

                if (result.isFeasible) {
                    Spacer(modifier = Modifier.height(12.dp))
                    BatteryHealthTip()
                }
            }
        }
    }
}

@Composable
private fun InfoItem(
    value: String,
    label: String,
    contentColor: Color
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineSmall.copy(
                fontWeight = FontWeight.SemiBold
            ),
            color = contentColor
        )
        Text(
            text = label,
            style = MaterialTheme.typography.bodySmall,
            color = contentColor.copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun BatteryHealthTip() {
    val tipColor = MaterialTheme.colorScheme.secondary
    
    Surface(
        color = tipColor.copy(alpha = 0.1f),
        shape = RoundedCornerShape(12.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Info,
                    contentDescription = null,
                    tint = tipColor,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "电池保养小贴士",
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium
                    ),
                    color = tipColor
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "• 慢充低电流对电池寿命更有益\n• 建议在使用前1小时充满\n• 日常保持20%-80%电量可延长电池寿命",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                lineHeight = 18.sp
            )
        }
    }
}

@Composable
private fun CarPickerDialog(
    cars: List<Car>,
    selectedCar: Car?,
    onCarSelected: (Car) -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { 
            Column {
                Text("选择车辆")
                Text(
                    text = "默认车辆会自动选中",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        },
        text = {
            Column {
                cars.forEach { car ->
                    val isSelected = car.id == selectedCar?.id
                    val isDefault = car.isDefault
                    
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                            .clickable { onCarSelected(car) },
                        color = if (isSelected) 
                            MaterialTheme.colorScheme.primaryContainer 
                        else 
                            MaterialTheme.colorScheme.surface,
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = isSelected,
                                onClick = { onCarSelected(car) }
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(
                                imageVector = if (car.iconType == CarIconType.TESLA)
                                    Icons.Default.ElectricCar else Icons.Default.DirectionsCar,
                                contentDescription = null,
                                tint = if (isSelected)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = car.name,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            fontWeight = if (isSelected) FontWeight.Medium else FontWeight.Normal
                                        )
                                    )
                                    if (isDefault) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Surface(
                                            color = MaterialTheme.colorScheme.primary,
                                            shape = RoundedCornerShape(4.dp)
                                        ) {
                                            Text(
                                                text = "默认",
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onPrimary
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = "${car.batteryCapacity} kWh",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            if (isDefault) {
                                Icon(
                                    imageVector = Icons.Default.Star,
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerWithDateDialog(
    initialDateTime: LocalDateTime,
    onDateTimeSelected: (LocalDateTime) -> Unit,
    onDismiss: () -> Unit,
    title: String
) {
    val today = LocalDate.now()
    val tomorrow = today.plusDays(1)

    val initialIsToday = initialDateTime.toLocalDate() == today

    var selectedDate by remember { mutableStateOf(if (initialIsToday) today else tomorrow) }

    fun nearestQuarterMinuteOnCircle(minute: Int): Int {
        val normalized = ((minute % 60) + 60) % 60
        val candidates = listOf(0, 15, 30, 45)
        fun circleDistance(a: Int, b: Int): Int {
            val d = kotlin.math.abs(a - b)
            return kotlin.math.min(d, 60 - d)
        }
        return candidates.minByOrNull { circleDistance(normalized, it) } ?: 0
    }

    // 通过重建 TimePickerState 实现选择手柄的吸附效果
    // Material3 TimePicker 不响应外部对 state.minute 的赋值，必须用 key() 强制重建
    var timePickerVersion by remember { mutableIntStateOf(0) }
    var recreateWithHour by remember { mutableIntStateOf(initialDateTime.hour) }
    var recreateWithMinute by remember { mutableIntStateOf(initialDateTime.minute) }

    val timePickerState = key(timePickerVersion) {
        rememberTimePickerState(
            initialHour = recreateWithHour,
            initialMinute = recreateWithMinute,
            is24Hour = true
        )
    }

    // 防抖 token，每次用户改变分钟时递增，用于取消过时的吸附操作
    var debounceToken by remember { mutableIntStateOf(0) }

    // 用户停止操作后计算吸附目标，通过重建 state 让手柄跳到吸附位置
    LaunchedEffect(timePickerState.minute) {
        // 跳过刚重建后的触发（此时 recreateWithMinute 已经是吸附值）
        if (timePickerState.minute == recreateWithMinute && timePickerState.hour == recreateWithHour) {
            return@LaunchedEffect
        }
        val token = ++debounceToken
        delay(180)
        if (token != debounceToken) return@LaunchedEffect
        val snapped = nearestQuarterMinuteOnCircle(timePickerState.minute)
        if (snapped != timePickerState.minute) {
            recreateWithHour = timePickerState.hour
            recreateWithMinute = snapped
            timePickerVersion++
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Material3 原生时间选择器
                TimePicker(
                    state = timePickerState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .scale(0.92f),
                    colors = TimePickerDefaults.colors(
                        clockDialColor = MaterialTheme.colorScheme.primaryContainer,
                        clockDialSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        clockDialUnselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        selectorColor = MaterialTheme.colorScheme.primary,
                        containerColor = MaterialTheme.colorScheme.surface,
                        periodSelectorBorderColor = MaterialTheme.colorScheme.outline,
                        periodSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                        periodSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        periodSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        periodSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        timeSelectorSelectedContainerColor = MaterialTheme.colorScheme.primary,
                        timeSelectorSelectedContentColor = MaterialTheme.colorScheme.onPrimary,
                        timeSelectorUnselectedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        timeSelectorUnselectedContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )

                Spacer(modifier = Modifier.height(6.dp))

                // 今天/明天选择（放到时间选择器下方）
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilterChip(
                        selected = selectedDate == today,
                        onClick = { selectedDate = today },
                        label = { Text("今天") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                    FilterChip(
                        selected = selectedDate == tomorrow,
                        onClick = { selectedDate = tomorrow },
                        label = { Text("明天") },
                        modifier = Modifier.weight(1f),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val rawDateTime = selectedDate.atTime(
                        timePickerState.hour,
                        nearestQuarterMinuteOnCircle(timePickerState.minute)
                    )
                    val now = LocalDateTime.now()
                    val adjustedDateTime = if (rawDateTime.toLocalDate() == now.toLocalDate() && !rawDateTime.isAfter(now)) {
                        snapToNext15MinInterval(now)
                    } else {
                        rawDateTime
                    }
                    onDateTimeSelected(adjustedDateTime)
                }
            ) {
                Text("确定")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        }
    )
}
