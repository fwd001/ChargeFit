# Android Architecture Rules

- UI 使用 Jetpack Compose
- 状态管理统一使用 StateFlow
- ViewModel 不允许直接访问网络
- Repository 负责数据聚合
- 所有 IO 操作必须 Dispatchers.IO
- 使用 Result 包装错误
- 网络层统一 Retrofit + OkHttp
- 数据层统一 Room