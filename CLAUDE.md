# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

AndroidShowcase 是一个 Jetpack Compose 音乐类 App 示例/模板项目（applicationId `com.leovp.androidshowcase`），采用 Clean Architecture 三层 + MVI + Hilt 的多模块结构，业务代码 100% Kotlin、构建脚本 100% Gradle Kotlin DSL。

它不是自包含的：基础能力来自 JitPack 上的 `com.leovp.android:*`（`gradle/libs.versions.toml` 中的 `leo-version`，当前 5.13.28）。这些库的源码就在本机同级目录的 `../android` 仓库（LeoAndroidBaseUtil），排查 `com.leovp.mvvm`、`com.leovp.compose`、`com.leovp.log`、`com.leovp.network`、`com.leovp.pref` 等包的行为时去那里读源码；注意该仓库的发布版本通常高于此处引用的版本。

## 环境与初始化

- JDK 17（`javaVersion`/`jvmVersion` = 17）、compileSdk/targetSdk 36、minSdk 25、Gradle 9.4.0、AGP 9.1.0、Kotlin 2.3.10。
- 仓库**不含** `gradle.properties` 与 `local.properties`（均被 .gitignore 忽略），克隆后必须先补齐，否则 configure 阶段就会失败：
  - `cp gradle.properties.template gradle.properties`，至少填 `apiBaseUrl`（`feature_base` 的 `buildConfigFieldFromGradleProperty("apiBaseUrl")` 会 `checkNotNull`，缺失即报错）以及 `leovp.store*` / `leovp.key*` 签名属性。
  - `local.properties` 写 `sdk.dir=...`，或设置 `ANDROID_HOME`。本机 SDK 位于 `/home/coding04/Android/Sdk`（可参考 `../android/local.properties`）。
- 依赖解析走阿里云/腾讯云镜像，wrapper 从华为云下载；JitPack 仅对 `com.leovp.android`、`io.karn`、`com.github.*` 开放（见 `settings.gradle.kts`）。
- 签名：debug 读 `config/sign/keystore.properties`（连同 `debug.keystore` 已入库）；release 优先读环境变量 `KEYSTORE_PATH` / `KEYSTORE_PASSWORD` / `KEY_ALIAS` / `KEY_PASSWORD`，其次读 `gradle.properties` 的 `leovp.*`，都没有则 `error()` 中断配置。V1–V4 签名全开。

## 常用命令

注意变体差异：**只有 `app` 模块有 product flavor（`dev` / `prod`），feature 库模块没有**，任务名因此不同。

```bash
./gradlew :app:assembleDevDebug            # 构建 dev debug APK（最常用）
./gradlew :app:assembleProdRelease         # 需要 release 签名凭据
./gradlew :app:testDevDebugUnitTest        # app 模块单测（带 flavor）
./gradlew :feature_base:testDebugUnitTest  # 库模块单测（无 flavor）
./gradlew :feature_base:testDebugUnitTest --tests "*ExampleUnitTest*"   # 只跑单个测试类
./gradlew staticCheck                      # 本地全量质量门禁
./gradlew detekt ktlintCheck               # 静态分析 + 格式检查
./gradlew ktlintFormat                     # 自动修格式（spotlessApply 亦可）
./gradlew dependencyUpdates                # 依赖更新报告
```

- `staticCheck`（定义在根 `build.gradle.kts`）聚合 `app:assembleAndroidTest`、`ktlintCheck`、`detekt`，以及各子模块的 `lintDebug` 和 `testDebugUnitTest`（显式排除 `app:testDebugUnitTest`——app 带 flavor，没有该任务）。它不执行真机测试。
- 测试框架是 **JUnit 5**（`de.mannodermaus.android-junit5` 插件），instrumentation 测试经 `AndroidJUnit5Builder` 接入；`libs.bundles.test` 只含 jupiter api/params，没有 mockk/robolectric。
- `assemble<Variant>` 由 `rename<Variant>Apk` 收尾，产出形如 `LeoAndroidShowcase-dev-debug-v1.0.5(105)-<时间戳>-<gitTag>-<commit数>.apk`，因此构建过程依赖 `git` 可用。
- release 变体的 `lintVital*` 任务被显式禁用（K2 兼容问题），`app` 与 `feature_base` 的 lint 还设了 `abortOnError = false`。

## 架构

### 模块依赖

```
app  ──implementation──>  feature_discovery / feature_my / feature_community / feature_main_drawer
                                      └──api──>  feature_base  ──api──>  com.leovp.android:* (JitPack)
```

`feature_base` 是唯一的依赖汇聚点，用 `api()` 对外暴露 Compose BOM、Material3、Navigation、Coil3、Net/OkHttp、kotlinx-serialization、mars-xlog 和 Leo 各库。**新增 feature 模块时只需 `api(projects.featureBase)`**，不要重复声明这些依赖——`feature_my` / `feature_community` / `feature_main_drawer` 的 build 文件就是最小样板。项目已启用类型安全 project accessor（`enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")`）。

每个模块有独立 `namespace` 与 `resourcePrefix`：`app_`、`bas_`、`dis_`、`my_`、`comm_`、`drawer_`。新增资源必须带本模块前缀。

### MVI 状态机

以 `feature_discovery/.../presentation/discovery` 为范本，三件套：

- `*Contract.kt`：`sealed interface *UiState : BaseState`（通常只有一个 `data class Content`，内含 `isLoading`、`exception`）+ `sealed interface *UiEvent`（用户意图）。
- `*ViewModel.kt`：继承 `BaseViewModel<State, Action>(initialState, uiEventManager)`（来自 `com.leovp.mvvm`），`fun onEvent(event)` 用 `when` 分发。**Action 是 ViewModel 的内嵌 `sealed interface ... : BaseAction.Simple<State>`，每个 Action 自己实现 `reduce(state): State`**；ViewModel 只调 `sendAction(...)`，不直接写状态。
- 一次性副作用（toast / loading / dialog / 导航）不进 state，而是经 `UiEventManager`（`ViewModelComponent` 作用域，由 `feature_base/event/UiEventModule.kt` 提供）发出，Composable 侧用 `CustomEventHandler(events = ..., navController = ..., snackbarHostState = ...)` 统一消费。ViewModel 里直接调 `showToast()` / `navigate(screen)` / `hideLoading()` 即可。
- 网络结果用 `ResultBiz` + `extractBizData(uiEventManager, result) { err, _ -> sendAction(LoadFailure(err)) }` 解包，错误上报已在其中统一处理。

两种写法并存：`app` 的 `MainViewModel` 把 `UiState`/`Action`/`MainUiEvent` 内嵌在 ViewModel 内，`feature_discovery` 则拆出独立 `*Contract.kt`。新代码跟随 Contract 风格。

### 导航（全类型安全，不要用字符串 route）

- 所有目的地集中声明在 `feature_base/src/main/kotlin/com/leovp/feature/base/ui/Screen.kt`：`@Serializable sealed class Screen`，带参数的用 `data class`（如 `Screen.Player(id, artist, track)`），并顺带携带 `nameResId` / `iconResId` 供底部导航和抽屉复用。字符串 route 已在历史提交中彻底移除，不要再引入。
- 导航句柄从 `LocalNavigationActions`（leo `lib-compose` 提供的 CompositionLocal）取，实现类是 `AppNavigationActions`，其 `navigate()` 用 `when(route)` 做**白名单**，未登记的 route 会 `error("Illegal route")`。
- 因此新增一个 Screen 要改三处：`Screen.kt` 定义、`AppNavigationActions.navigate()` 登记（决定 popUpTo / singleTop / saveState 策略）、`app/ui/AppNavGraph.kt` 某个 `addXxxGraph()` 里的 `composable<Screen.Xxx>`。NavHost 在 `MainActivity.ShowcaseApp()` 中把 `addAppMainGraph` / `addAppDrawerGraph` / `addPlayerGraph` / `addCommentGraph` 组装起来。
- 状态栏样式是**逐目的地**的：每个 `composable<T>` 内各自包一层 `ImmersiveTheme(systemBarColor, lightSystemBar, dynamicColor)`，不在 Activity 统一设置。

### 数据层与 testdata 的特殊约定（易踩坑）

每个 feature 的 `testdata/` 位于 **`main` 源集**（不是 `test`），同时服务 `@Preview` 与运行时 Hilt 图：

- `testdata/local/datasource/Local*DataSource.kt`——硬编码假数据，实现真实的 `*DataSource` 接口。
- `testdata/Preview*Module.kt`——Hilt `@Module`，把 `Local*DataSource` 绑定到 `*DataSource` 接口，并在 `companion object` 暴露 `previewXxxUseCase` 供 `@Preview` 直接构造 ViewModel。
- 实际后果：`*DataSource` 接口在 Hilt 图里**只有 Preview 模块这一个绑定**；真实的 `*RepositoryImpl` 虽然注入了 `dataSource` 却标着 `@Suppress("unused")`，数据实际是用 Net 的 `Get<T>()` 直连 `GlobalConst` 中的 HTTP 路径（网易云音乐风格接口）取的。要接入真实远端数据源时先理清这一层，别误以为 `Local*DataSource` 只在预览里用。
- Composable 预览统一包 `PreviewWrapper` / `PreviewWrapperNoTheme`（`feature_base/ui/PreviewWrapper.kt`），它负责初始化 `PrefContext` 和 `LocalNavigationActions`，否则预览会崩。

### 基础设施

- **网络**：Net（drake）+ OkHttp。`RequestUtil.initNetEngine()` 在 `MainActivity.onCreate` 调用，装配 UA / Header / 日志 / 重试拦截器与 `SerializationConverter`；baseUrl 为 `GlobalConst.API_BASE_URL` → `BuildConfig.GRADLE_API_BASE_URL` → gradle 属性 `apiBaseUrl`。所有 API 路径常量集中在 `feature_base/GlobalConst.kt`。
- **日志**：`com.leovp.log.base.{d,i,w,e}`（lambda 形式 + TAG），实现是 mars-xlog 封装的 `MarsXLog`，必须在 `CustomApplication.onCreate` 中最先 `LogContext.setLogImpl(...)`。控制台日志开关为 `BuildConfig.CONSOLE_LOG_OPEN`，在 `androidComponents.onVariants` 中按变体注入（`prodRelease` 关闭）。
- **主题**：`feature_base` 的 `com.leovp.ui.theme`（`AppTheme`、`ImmersiveTheme`、`Color/Shape/Typography`）——注意包名不带 `feature.base` 段。
- **应用初始化**：`CustomApplication`（`@HiltAndroidApp` + Coil3 `SingletonImageLoader.Factory`，自定义内存/磁盘缓存）与 `utils/InitManager.init()`（CrashHandler、LeoToast、PrefContext、Notify 通道）。

## 代码质量与风格

- detekt（`config/detekt.yml`，`maxIssues: 0`）、ktlint（android 模式，`ignoreFailures = false`）、spotless 应用于 **allprojects**（含根项目，`*.kts` 也在检查范围）。零容忍意味着重构后必须顺手清掉随之失效的 import 与私有成员。
- 行宽 120。确需超长（例如大段假数据）时沿用现有做法：文件顶部加 `@file:Suppress("ktlint:standard:max-line-length", "MaximumLineLength", "MaxLineLength", "LongLine")`。
- 文件头 KDoc 固定格式：`Author: Michael Leo` + `Date: yyyy/M/d HH:mm`。
- detekt 禁止 `TODO` / `FIXME` / `STOPSHIP` 注释。
- jacoco 需在模块 build 文件顶部 `apply(from = "../config/jacoco.gradle.kts")` 并添加 `jacoco` 插件（各模块均已如此）；sonarqube 插件也是逐模块应用的。

## 规范文档

`00-skills/` 下三份中文文档（`AndroidShowcase_Framework_And_Coding_Standard.md`、`android-project-specification.md`、`android-showcase-project-generator.md`）记录了本项目的框架/编码规范，以及「照此模板生成新项目」的操作说明，适合了解设计意图。但其中部分数值已与代码脱节（例如写 `minSdk 24`、`resourcePrefix = "feature_base_"`），**事实一律以 `gradle/libs.versions.toml` 和各模块 `build.gradle.kts` 为准**。

## 语言约定

- 文档（含本文件）与对话使用中文，不维护英文版，除非用户明确要求中英双语。
- Git commit message 与代码注释（含 KDoc）使用英文，简短祈使句，可用 `fix(scope): ...` 这类前缀。
