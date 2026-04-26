# ChargeFit - 充电管家 产品规格文档

## 1. 项目概述

**项目名称：** ChargeFit（充电管家）
**项目类型：** Android 原生应用
**最低 SDK：** Android 15（API 35）
**目标 SDK：** Android 15（API 35）
**开发语言：** Kotlin 1.9.x
**架构模式：** MVVM + Clean Architecture
**UI 框架：** Jetpack Compose（Material Design 3）

---

## 2. 功能规格

### 2.1 车辆管理模块

| 功能 | 描述 |
|------|------|
| 车辆列表 | 显示用户添加的所有车辆 |
| 添加车辆 | 输入车辆名称、电池容量（kWh） |
| 编辑车辆 | 修改车辆信息 |
| 删除车辆 | 删除车辆 |
| 选择默认车辆 | 设置默认车辆，计算时优先使用 |
| 图标选择 | Tesla / Generic EV 两种图标 |

**数据模型：**
```
Car {
    id: Long (主键)
    name: String
    batteryCapacity: Float (kWh)
    iconType: Enum (TESLA, GENERIC)
    isDefault: Boolean
    createdAt: Long
}
```

### 2.2 充电配置模块

| 功能 | 描述 |
|------|------|
| 电压设置 | 固定 220V（仅显示） |
| 最大电流 | 5A ~ 32A 滑块调节 |
| 电流步进 | 1A 或 5A 可选 |
| 保存配置 | 持久化到 DataStore |

**数据模型：**
```
ChargerConfig {
    voltage: Int (220V 固定)
    maxCurrent: Int (5~32A)
    currentStep: Int (1 或 5)
}
```

### 2.3 充电计算模块（核心）

**输入参数：**
- 当前电量（%）：Slider，0~100
- 目标出发时间（HH:mm）：时间选择器
- 当前时间：自动获取
- 车辆电池容量（kWh）：从选中车辆获取
- 充电器最大电流（A）：从配置获取

**计算公式：**

```kotlin
// Step 1: 计算需要补充的电量
needKwh = batteryCapacity * (targetPercent - currentPercent) / 100

// Step 2: 计算剩余时间（分钟）
remainingMinutes = targetTime - currentTime

// Step 3: 计算所需功率
powerKw = voltage * currentA / 1000

// Step 4: 计算充满所需时间
chargingHours = needKwh / powerKw
chargingMinutes = chargingHours * 60

// Step 5: 判断是否可行
isFeasible = chargingMinutes <= remainingMinutes

// Step 6: 推荐电流（如果原始电流不可行，逐步降低）
if (!isFeasible) {
    recommendedCurrent = needKwh / (remainingMinutes / 60) * 1000 / voltage
}
```

**输出结果：**
- 推荐充电电流（A）
- 预计充电时长
- 预计充满时间
- 可行性判断

---

## 3. UI/UX 规格

### 3.1 页面结构

```
App
├── 首页（计算页面）
│   ├── 车辆选择卡片
│   ├── 当前电量 Slider
│   ├── 出发时间选择器
│   ├── 计算结果展示
│   └── 一键计算按钮
├── 车辆管理页面
│   ├── 车辆列表
│   ├── 添加/编辑对话框
│   └── 删除确认对话框
└── 设置页面
    ├── 充电配置
    └── 关于
```

### 3.2 导航

- 底部导航栏（Bottom Navigation）
- 3 个 Tab：首页 / 车辆 / 设置

### 3.3 视觉风格

**主题：** Material Design 3（Material You）
**配色方案：**
- 主色：#2196F3（蓝色，代表电动/能源）
- 次色：#4CAF50（绿色，代表充电/完成）
- 背景：系统自适应（Light/Dark）
- 错误色：#F44336

**字体：** Roboto / 系统默认

**间距：** 8dp 基准网格

### 3.4 关键组件

| 组件 | 描述 |
|------|------|
| CarSelectCard | 车辆选择卡片，带图标和名称 |
| BatterySlider | 电量滑块，带百分比显示 |
| TimePickerButton | 时间选择按钮 |
| ResultCard | 计算结果展示卡片 |
| ChargerConfigCard | 充电器配置卡片 |

---

## 4. 技术架构

### 4.1 项目结构（Package by Feature）

```
com.chargefit
├── data
│   ├── local
│   │   ├── CarDao.kt
│   │   ├── CarDatabase.kt
│   │   └── ChargerConfigDataStore.kt
│   └── repository
│       ├── CarRepository.kt
│       └── ConfigRepository.kt
├── domain
│   ├── model
│   │   ├── Car.kt
│   │   └── ChargerConfig.kt
│   ├── repository
│   │   ├── ICarRepository.kt
│   │   └── IConfigRepository.kt
│   └── usecase
│       └── CalculateChargingUseCase.kt
├── ui
│   ├── theme
│   │   ├── Color.kt
│   │   ├── Theme.kt
│   │   └── Type.kt
│   ├── home
│   │   ├── HomeScreen.kt
│   │   └── HomeViewModel.kt
│   ├── cars
│   │   ├── CarsScreen.kt
│   │   ├── CarsViewModel.kt
│   │   └── AddEditCarDialog.kt
│   └── settings
│       ├── SettingsScreen.kt
│       └── SettingsViewModel.kt
├── navigation
│   └── AppNavigation.kt
└── ChargeFitApp.kt
```

### 4.2 依赖库

| 库 | 版本 | 用途 |
|----|------|------|
| Jetpack Compose BOM | 2024.02.00 | UI 框架 |
| Material3 | (BOM) | Material Design |
| Room | 2.6.1 | 本地数据库 |
| DataStore | 1.0.0 | 配置存储 |
| Navigation Compose | 2.7.7 | 导航 |
| Lifecycle ViewModel | 2.7.0 | ViewModel |
| Hilt | 2.50 | 依赖注入 |
| Kotlinx Coroutines | 1.7.3 | 协程 |

### 4.3 数据存储

- **车辆数据：** Room 数据库
- **配置数据：** DataStore Preferences
- **默认车辆：** Room + DataStore

---

## 5. 验收标准

### 5.1 功能验收

- [ ] 可以添加、编辑、删除车辆
- [ ] 可以设置默认车辆
- [ ] 可以配置最大电流和步进
- [ ] 输入电量和时间后能正确计算推荐电流
- [ ] 计算结果正确显示预计时长和充满时间
- [ ] 当所需电流超出最大电流时给出提示

### 5.2 UI 验收

- [ ] 底部导航正常切换
- [ ] 车辆列表正确显示
- [ ] 电量滑块正常工作
- [ ] 时间选择器正常工作
- [ ] 结果卡片正确展示计算结果
- [ ] 支持浅色/深色主题

### 5.3 性能验收

- [ ] 冷启动时间 < 2s
- [ ] 计算响应时间 < 100ms
- [ ] 数据库操作无 ANR

---

## 6. 后续迭代（V2.0）

- 支持谷时充电提醒
- 支持充电费用估算
- 支持历史充电记录
- 支持 Apple Watch / 手表 App
