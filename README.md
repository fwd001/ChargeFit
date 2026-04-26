# 充电保养管家

一个面向电动车用户的充电决策工具：根据当前电量、可用时段和车辆参数，计算推荐充电电流，并给出预计充满时间。

![首页截图](home.jpg)

## 主要功能

- 充电电流智能推荐（支持步进和最大电流限制）
- 当前电量区间控制（10%~90%）与实时计算反馈
- 开始/结束时间选择（分钟按 15 分钟步进自动吸附）
- 多车辆管理与默认车辆切换
- 充电结果展示（推荐电流、功率、充电时长、预计充满时间）

## 为什么使用

- 减少“凭感觉”充电，提升充电计划可控性
- 在满足出发时间的同时尽量温和充电
- 常用参数本地保存，打开即用，适合日常持续使用

## 快速开始

```bash
git clone https://github.com/<your-username>/ChargeFit.git
```

1. 使用 Android Studio 打开项目  
2. Sync Gradle 后运行 `app` 模块

## 生产包构建

1. 复制 `keystore.properties.example` 为 `keystore.properties`
2. 填入本地签名信息（该文件已被 `.gitignore` 忽略）
3. 执行：

```bash
./gradlew :app:assembleRelease
```

生成物位置：

- `app/build/outputs/apk/release/`

## 版本规则

- 当前初始版本：`1.0.0`
- 每次执行 build（assemble/bundle/build）自动版本递增：
  - 次位 +1（例如 `1.0.0 -> 1.0.1`）
  - 逢 10 进位（`1.0.9 -> 1.1.0`）
  - 再逢 10 继续进位（`1.9.9 -> 2.0.0`）
- 版本号存储在根目录 `version.properties` 中

## 开源协议

MIT
