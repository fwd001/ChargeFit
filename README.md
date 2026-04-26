# ChargeFit 充电管家

智能电动车充电电流计算工具，根据当前电量、出发时间和电池容量，自动计算最优充电电流（5A~32A）。

## 功能

- **智能计算** - 输入电量和出发时间，一键获取最优充电电流
- **多车管理** - 支持添加多辆电动车，灵活切换
- **灵活配置** - 自定义最大电流和电流步进（1A/5A）
- **实时反馈** - 显示预计充电时长和充满时间

## 技术栈

- Kotlin + Jetpack Compose
- Material Design 3
- MVVM + Clean Architecture
- Hilt 依赖注入
- Room 数据库
- DataStore 配置存储

## 截图

> (待添加)

## 安装

```bash
# 克隆项目
git clone https://github.com/your-username/ChargeFit.git

# 打开 Android Studio
# Sync Gradle > Build > Run
```

或直接安装 `app/build/outputs/apk/debug/app-debug.apk`

## 使用

1. **添加车辆** - 进入「车辆」页面，点击 + 添加你的电动车
2. **设置参数** - 在「设置」中配置充电桩最大电流
3. **开始计算** - 首页输入当前电量和出发时间，即可获得推荐电流

## 开源协议

MIT License
