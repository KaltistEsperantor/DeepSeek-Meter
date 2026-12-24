# DeepSeek Meter

项目地址：https://github.com/KaltsitEsperantor/DeepSeek-Meter

仅面向 Android 的 DeepSeek Token / 费用监控 App。技术栈为 Kotlin、Jetpack Compose、Material 3、ViewModel、StateFlow、Coroutines、DataStore 和 Android WebView。

## 构建

要求：

- JDK 21
- Android SDK Platform 35
- Build Tools 36.0.0
- Gradle 8.14.4

```powershell
.\gradlew.bat assembleDebug
```

APK 输出：

`app/build/outputs/apk/debug/app-debug.apk`

## 官方数据来源

登录页：`https://platform.deepseek.com/sign_in`

登录成功后从官方页面的 `localStorage["userToken"]` 读取 Session，并以：

`Authorization: Bearer <session>`

访问官方前端正在使用的接口：

- `GET /api/v0/users/get_user_summary`
- `GET /api/v0/usage/by_api_key/amount?start=&end=&tz=`
- `GET /api/v0/usage/by_api_key/cost?start=&end=&tz=`

充值按钮打开官方 `https://platform.deepseek.com/top_up`，不调用或虚构充值接口。

## 统计规则

- 剩余余额：官方 `normal_wallets` + `bonus_wallets` 的 `balance`。
- 已使用：官方 `total_costs.amount`。
- 总额度：由 `剩余余额 + 已使用` 计算，保证环形图 100% 关系成立。
- 今日/本月费用：对官方 cost 接口按当前设备时区和日期聚合。
- 输入 Token：`PROMPT_CACHE_HIT_TOKEN + PROMPT_CACHE_MISS_TOKEN`。
- 输出 Token：`RESPONSE_TOKEN`。
- 总 Token：输入 + 输出；Cache Hit 是输入的一部分，不重复相加。
- 模型统计：按官方返回的 `model` 动态聚合，并按主币种费用、Token 用量排序。
- 趋势：当前月份每天一个数据点；输入拆分为缓存未命中和 Cache Hit，输出单独显示。
- 消费金额趋势：使用官方 cost 接口的 API Key、模型维度和每日费用，支持按 API Key、模型/调用类型、以及 API Key × 模型组合堆叠查看。

## 设置页面

设置页采用“分组标题 + 单行列表项 + 右侧 `>`”的纵向列表，共三组 3 / 5 / 4 项：

- 通用（3 项）：语言、自动刷新、全局字体大小。
- 显示与提醒（5 项）：全局自定义字体、环形图颜色、今日消费预警、低余额提醒、通知权限。
- 账号与关于（4 项）：登录与安全、检查更新、GitHub 仓库、关于应用。

点击列表项进入对应设置详情；左上角“← 返回”或 Android 系统返回键返回设置列表。

## 模型页面可视化

- 单条粗线消费分布：支持已使用、按 API Key、按模型调用类型切换，不同分段使用不同颜色。
- 年度消费热力图：GitHub 风格日历热力图，蓝色深浅表示消费金额，宽度随屏幕自适应。

## 全局字体

设置页提供 90%、100%、115%、130% 四档全局字体比例，并支持选择 TTF/OTF/TTC 字体文件作为全局自定义字体。选择的字体会复制到应用生成的 `files/fonts/` 目录后使用。

## App 内更新

更新检查仍来自 GitHub Releases；APK 使用应用内流式下载器保存到 `files/updates/`，界面显示进度条，下载完成后通过 FileProvider 调用 Android 系统安装器，不跳转浏览器。

## 状态与更新

- DeepSeek Status 页面使用 FlashDuty 官方状态数据接口，显示整体状态、服务组件、90 天可用性、当前事件和最近事件。
- 服务异常时，主页面顶部显示可关闭提示；状态变化后会再次提示。
- 启动时自动检查 GitHub Releases 更新，设置页也可手动检查。
- 发现新版本时显示更新弹窗，可在应用内下载、查看进度并安装 APK。

## 多语言

设置页可在以下语言之间即时切换并持久化：

- 中文
- English
- Русский
- 日本語
- 한국어
- Deutsch
- Italiano
- Español

界面、登录页、设置、模型页、错误提示和系统通知均使用当前语言。

## 安全

- Session 使用 Android Keystore AES-GCM 加密。
- 密文存储在 DataStore；不保存明文 Token。
- 不输出 Token 或请求头到 Logcat。
- Android 13+ 在启用通知时请求 `POST_NOTIFICATIONS`。
- 今日阈值按自然日和阈值去重；低余额采用进入/离开状态去重，持续低余额不会重复提醒。
