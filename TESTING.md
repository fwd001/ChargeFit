# ChargeFit 测试文档

## 测试概述

本项目包含完整的测试套件，确保核心功能稳定可靠。每次修改代码后，请运行测试以验证没有破坏现有功能。

## 测试结构

```
app/src/test/java/com/chargefit/
├── domain/
│   ├── usecase/
│   │   └── CalculateChargingUseCaseTest.kt    # 充电计算核心逻辑测试
│   └── model/
│       └── ModelTest.kt                        # 数据模型测试
├── ui/home/
│   ├── HomeViewModelTest.kt                    # ViewModel测试
│   └── HomeUiStateTest.kt                      # UI状态测试
└── data/repository/
    └── CarRepositoryTest.kt                    # 车辆仓库测试

app/src/androidTest/java/com/chargefit/
└── ExampleInstrumentedTest.kt                  # 仪器测试示例
```

## 测试分类

### 1. 单元测试 (Unit Tests)

#### CalculateChargingUseCaseTest - 充电计算核心逻辑
- **基础功能测试**: 正常参数计算、时间边界检查
- **电流计算测试**: 100%电量、0%电量、电流步进
- **电压类型测试**: 单相电vs三相电功率对比
- **边界条件测试**: 极短/极长充电时间、大小电池容量
- **结果格式测试**: 时间格式、消息内容验证

#### ModelTest - 数据模型
- **Car模型**: 默认值、全参数、图标类型
- **ChargerConfig**: 默认值、三相电配置、电压类型
- **ChargingResult**: 可行/不可行场景、空值处理

#### HomeViewModelTest - 首页ViewModel
- **初始化测试**: 默认状态、默认车辆选择、首车选择
- **车辆选择**: 切换车辆、偏好加载
- **电量更新**: 状态更新、仓库保存、重新计算
- **时间更新**: 开始/结束时间、自定义切换
- **时间警告**: 无效时间检测、有效时间通过
- **空状态**: 无车辆处理
- **计算结果**: 初始化计算、占位符显示

#### HomeUiStateTest - UI状态
- **状态创建**: 从偏好设置创建、车辆选择逻辑
- **时间处理**: 开始/结束时间、日期偏移
- **默认状态**: 初始值验证

#### CarRepositoryTest - 车辆数据仓库
- **查询操作**: 所有车辆、默认车辆、ID查询
- **数据操作**: 插入、更新、删除
- **默认设置**: 清除并设置新默认
- **类型转换**: Entity-Domain双向转换

## 运行测试

### 快速运行单元测试

```bash
./gradlew test
```

或使用脚本：

```bash
./run_tests.sh unit
```

### 运行所有测试（包括仪器测试）

```bash
./run_tests.sh all
```

### 生成测试覆盖率报告

```bash
./run_tests.sh coverage
```

## 持续集成检查清单

在提交代码前，请确保：

- [ ] `./gradlew test` 通过所有测试
- [ ] 新功能有对应的单元测试
- [ ] 修改的功能相关测试仍然通过
- [ ] 边界条件被测试覆盖

## 测试最佳实践

### 1. 命名规范
测试方法名使用反引号包裹的描述性名称：
```kotlin
@Test
fun `calculate with normal parameters returns feasible result`() {
    // 测试代码
}
```

### 2. 测试结构
每个测试遵循 Arrange-Act-Assert 模式：
```kotlin
@Test
fun `example test`() {
    // Arrange - 准备数据
    val input = createTestData()
    
    // Act - 执行操作
    val result = useCase.invoke(input)
    
    // Assert - 验证结果
    assertThat(result).isEqualTo(expected)
}
```

### 3. 边界条件
始终测试边界值：
- 最小值/最大值
- 空值/零值
- 无效输入

### 4. Mock使用
使用 MockK 进行依赖模拟：
```kotlin
val repository = mockk<ICarRepository>()
coEvery { repository.getAllCars() } returns flowOf(testCars)
```

### 5. 异步测试
使用 Turbine 测试 Flow：
```kotlin
viewModel.uiState.test {
    val state = awaitItem()
    assertThat(state.cars).isNotEmpty()
    cancelAndIgnoreRemainingEvents()
}
```

## 添加新测试

当添加新功能时，请同时添加对应的测试：

1. **UseCase**: 在 `domain/usecase/` 添加测试
2. **ViewModel**: 在 `ui/home/` 添加测试
3. **Repository**: 在 `data/repository/` 添加测试
4. **Model**: 在 `domain/model/` 添加测试

## 故障排除

### 测试失败常见原因

1. **时区问题**: 确保使用固定时区进行时间相关测试
2. **并发问题**: 使用 `StandardTestDispatcher` 控制协程
3. **Flow测试**: 记得调用 `cancelAndIgnoreRemainingEvents()`

### 调试测试

```bash
# 运行单个测试类
./gradlew test --tests "com.chargefit.domain.usecase.CalculateChargingUseCaseTest"

# 运行单个测试方法
./gradlew test --tests "com.chargefit.domain.usecase.CalculateChargingUseCaseTest.calculate with normal parameters returns feasible result"

# 查看详细输出
./gradlew test --info
```

## 测试统计

当前测试覆盖：
- **单元测试**: 40+ 个测试用例
- **核心计算逻辑**: 100% 覆盖
- **数据模型**: 100% 覆盖
- **ViewModel**: 主要功能覆盖

---

**注意**: 每次修改后运行 `./run_tests.sh unit` 确保功能稳定！
