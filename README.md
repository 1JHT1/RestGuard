<div align="center">

# RestGuard · 电脑使用健康小管家

**每隔一段时间，在屏幕正中央弹出一个 3D 像素小人，提醒你：时间到了，该休息了。**

[![Java](https://img.shields.io/badge/Java-17%2B-orange?style=flat-square&logo=openjdk&logoColor=white)](https://www.oracle.com/java/)
[![Dependencies](https://img.shields.io/badge/dependencies-0-brightgreen?style=flat-square)](pom.xml)
[![Platform](https://img.shields.io/badge/platform-Windows%20%7C%20macOS%20%7C%20Linux-1f6feb?style=flat-square)](#环境要求)
[![Node](https://img.shields.io/badge/node-%E2%89%A518-339933?style=flat-square&logo=nodedotjs&logoColor=white)](package.json)
[![License](https://img.shields.io/badge/license-MIT-blue?style=flat-square)](#license)

[功能特性](#功能特性) · [快速开始](#快速开始) · [配置说明](#配置说明) · [构建与结构](#构建说明) · [常见问题](#常见问题)

</div>

![RestGuard 提醒弹窗预览](preview.png)

---

## 简介

RestGuard 是一个用 **Java 17 + Swing/Java2D** 实现的桌面健康提醒工具，**零第三方依赖**，打包为单个可执行 JAR。

启动后常驻系统托盘，不占任务栏、不弹控制台；到点后在屏幕中央全屏弹出半透明提醒：一个带挤出厚度的 3D 像素小人缓缓呼吸浮动，周围光晕脉动、粒子上升，配以倒计时进度条。点击任意位置或超时后自动淡出，回到后台继续计时。

- 支持 `npm run dev` 一条命令后台启动
- 支持 `run.bat` 一键启动、`javaw -jar` 静默启动
- 支持 Windows / macOS / Linux（透明窗口效果取决于桌面环境）

> 详细设计与实现说明见 [开发文档.md](开发文档.md)。

---

## 功能特性

| | 功能 | 说明 |
| :-: | --- | --- |
| **R1** | 后台常驻 | `javaw` 启动无控制台窗口、不占任务栏，仅在系统托盘显示蓝色时钟图标 |
| **R2** | 定时提醒 | 默认每 45 分钟提醒一次；下一次提醒从「上次提醒结束」后开始计时 |
| **R3** | 屏幕居中 | 全屏半透明遮罩 + 屏幕正中央提醒面板，置顶显示且不抢焦点 |
| **R4** | 像素 3D 小人 | 16×24 像素角色，多层暗色挤出厚度、呼吸浮动、地面投影、光晕与脉动光环 |
| **R5** | 特效与倒计时 | 青蓝色上升粒子与十字星点、整体淡入淡出、24 段像素倒计时条（最后 5 秒变暖黄） |
| **R6** | 两种关闭方式 | 点击任意位置立即淡出关闭；到达设定时长后自动淡出关闭（默认 20 秒） |
| **R7** | 全面可配置 | 提醒间隔、提醒时长、多屏、置顶、提示音均可通过配置文件或命令行调整 |
| **R8** | 单实例保护 | 基于文件锁，同一时间只运行一个实例，重复启动自动退出 |
| **R9** | 多种启动方式 | `npm run dev` / `run.bat` / `java -jar`，首次运行自动生成默认配置 |

---

## 环境要求

| 依赖 | 版本 | 是否必需 |
| --- | --- | --- |
| JDK | 17 及以上 | 必需（运行与编译） |
| Node.js | 18 及以上 | 可选（`npm run dev` / `npm run build` 包装脚本） |
| Maven | 3.8 及以上 | 可选（`npm run build` 优先调用，找不到时回退到 `javac + jar`） |

---

## 快速开始

```bash
git clone <repo-url> TimeTask
cd TimeTask
npm run dev
```

命令会按需构建 `target/restguard.jar`，随后以 `javaw` 在后台启动，立即返回并在系统托盘出现蓝色时钟图标。

### 方式一：npm 脚本（推荐）

| 命令 | 说明 |
| --- | --- |
| `npm run dev` | 后台启动，无控制台窗口 |
| `npm run dev -- --interval=30 --reminder=15` | 透传参数给 RestGuard（`--` 之后原样传入） |
| `npm run dev:fg` | 前台运行并显示控制台日志，`Ctrl+C` 结束 |
| `npm run build` | 强制重新构建 `target/restguard.jar` |

常用示例：

```bash
# 每 30 分钟提醒一次，每次显示 15 秒
npm run dev -- --interval=30 --reminder=15

# 静音 + 所有屏幕显示
npm run dev -- --no-sound --all-screens

# 前台调试：每 1 分钟提醒一次，每次 10 秒
npm run dev:fg -- --interval=1 --reminder=10
```

包装脚本专用参数：

| 参数 | 说明 |
| --- | --- |
| `--foreground` / `-f` | 前台运行并显示控制台输出 |
| `--no-build` | 跳过按需构建，直接使用现有 JAR |
| `--wrapper-help` | 显示包装脚本帮助：`npm run dev -- --wrapper-help` |

### 方式二：`run.bat` 一键启动

双击 `run.bat`，或在命令行中执行：

```bat
run.bat
run.bat --interval=30 --reminder=15
```

等价于 `start "" javaw -jar target\restguard.jar %*`，参数同样会透传给 RestGuard。

### 方式三：直接运行 JAR

```bash
# 构建（任选其一）
mvn clean package
npm run build

# 后台启动（推荐，无控制台窗口）
javaw -jar target/restguard.jar

# 前台启动（可查看控制台输出）
java -jar target/restguard.jar --interval=30 --reminder=15 --no-sound

# 查看帮助 / 版本
java -jar target/restguard.jar --help
java -jar target/restguard.jar --version
```

---

## 配置说明

### 配置文件

首次启动会自动生成 `~/.restguard/config.properties`：

- Windows：`C:\Users\<用户名>\.restguard\config.properties`
- macOS / Linux：`~/.restguard/config.properties`

```properties
# RestGuard 电脑使用安全管家配置文件
# 修改后重启 RestGuard 即可生效

# 提醒间隔（分钟），默认 45
interval.minutes=45
# 单次提醒持续时长（秒），超时自动关闭，默认 20
reminder.seconds=20
# 多屏策略：true = 所有屏幕都显示，false = 仅主屏
all.screens=false
# 是否置顶显示
always.on.top=true
# 是否播放提示音
sound=true
```

| 配置项 | 说明 | 允许值 | 默认值 |
| --- | --- | --- | --- |
| `interval.minutes` | 提醒间隔（分钟） | 1 ~ 1440 的整数 | `45` |
| `reminder.seconds` | 单次提醒时长（秒） | 1 ~ 3600 的整数 | `20` |
| `all.screens` | 是否所有屏幕都显示 | `true` / `false` | `false` |
| `always.on.top` | 是否置顶 | `true` / `false` | `true` |
| `sound` | 是否播放提示音 | `true` / `false` | `true` |

> [!NOTE]
> 修改配置文件后需要**重启 RestGuard**（右键托盘图标 → 退出，再重新启动）才会生效。非法取值会被记录到日志并忽略，不会导致程序崩溃。

### 命令行参数

| 参数 | 说明 | 默认值 |
| --- | --- | --- |
| `--interval=N` | 提醒间隔（分钟，1 ~ 1440） | `45` |
| `--reminder=N` | 单次提醒时长（秒，1 ~ 3600） | `20` |
| `--all-screens` | 所有屏幕都显示提醒 | 仅主屏 |
| `--no-sound` | 关闭提示音 | 开启 |
| `--help`, `-h` | 打印帮助 | |
| `--version`, `-V` | 打印版本号 | |

> [!TIP]
> 优先级：**命令行参数 > 配置文件 > 内置默认值**。同时兼容 `--interval=30` 与 `--interval 30` 两种写法。

### 系统托盘菜单

右键托盘图标：

| 菜单项 | 行为 |
| --- | --- |
| **立即休息** | 立刻弹出提醒（即使处于暂停状态也会弹出）；双击托盘图标同样触发 |
| **暂停提醒** | 勾选后到点不再弹窗，取消勾选后恢复自动提醒 |
| **退出** | 停止调度、关闭窗口并释放单实例锁 |

### 运行文件位置

| 文件 | 路径（Windows） | 说明 |
| --- | --- | --- |
| 配置文件 | `%USERPROFILE%\.restguard\config.properties` | 首次运行自动生成 |
| 运行日志 | `%USERPROFILE%\.restguard\restguard.log` | 超过 2MB 自动轮转为 `restguard.log.1` |
| 单实例锁 | `%USERPROFILE%\.restguard\restguard.lock` | 进程退出后由系统自动释放 |

### 显示效果

弹出时全屏覆盖半透明暗色遮罩，正中央依次呈现：

1. 淡蓝色呼吸光晕与两层脉动光环，脚下椭圆地面投影
2. 3D 像素小人：棕色头发、蓝色上衣，多层暗色挤出形成厚度，随相位轻微摆动并上下呼吸浮动
3. 从角色周围持续升起的青蓝色方块粒子与十字星点
4. 白色粗体标题「该休息一下啦！」，浅蓝副标题「剩余 N 秒 · 点击任意位置关闭」
5. 24 段像素风倒计时条，剩余不足 5 秒时变为暖黄色

动画时序：`0 ~ 0.3s` 淡入；全程小人浮动、挤出厚度与光晕呼吸、粒子上升；点击任意位置或超时后约 `0.3s` 淡出并销毁窗口，随后重新开始下一轮计时。

---

## 构建说明

| 方式 | 命令 | 说明 |
| --- | --- | --- |
| Maven | `mvn clean package` | 产物固定为 `target/restguard.jar`（已配置 `Main-Class`） |
| npm 包装 | `npm run build` | 优先调用 Maven；未安装 Maven 或构建失败时自动回退到 `javac + jar` |

`npm run build` 的回退流程只需要 JDK 17+：

```bash
javac --release 17 -encoding UTF-8 -d target/classes $(find src/main/java -name '*.java')
jar cfe target/restguard.jar com.restguard.Main -C target/classes .
```

`npm run dev` 会自动判断：当 JAR 不存在，或 `pom.xml` / 任意 Java 源文件比 JAR 新时自动重新构建，否则直接启动。

### 项目结构

```text
TimeTask/
├── package.json                  # npm run dev / dev:fg / build 脚本入口
├── scripts/
│   ├── build.mjs                 # 按需构建：优先 Maven，回退 javac + jar
│   └── npm-dev.mjs               # npm run dev 包装：后台/前台启动与参数透传
├── pom.xml                       # Maven 构建配置（可执行 JAR）
├── run.bat                       # Windows 一键后台启动
├── preview.png                   # 提醒界面预览图
├── README.md
├── 开发文档.md                   # 需求与设计文档
└── src/main/java/com/restguard/
    ├── Main.java                 # 入口：参数解析、单实例、托盘、调度、常驻
    ├── config/
    │   └── AppConfig.java        # 默认值 + 配置文件 + 命令行参数与校验
    ├── timer/
    │   └── RestScheduler.java    # 单线程定时调度（fixedDelay、防重入、暂停/立即休息）
    ├── ui/
    │   ├── TrayManager.java      # 系统托盘图标与菜单（代码绘制 16×16 图标）
    │   ├── ReminderWindow.java   # 全屏透明置顶 JWindow，多屏支持，阻塞等待关闭
    │   └── ReminderPanel.java    # 遮罩、光晕、光环、投影、小人、粒子、文字与倒计时
    ├── render/
    │   ├── PixelCharacter.java   # 16×24 像素角色 + 多层暗色挤出 + 呼吸浮动
    │   └── ParticleSystem.java   # 上升粒子与十字星点
    └── util/
        ├── Log.java              # 控制台 + UTF-8 文件日志（超 2MB 轮转）
        └── SingleInstance.java   # FileChannel.tryLock 单实例锁
```

---

## 停止程序

- 右键托盘图标 → **退出**（推荐，会停止调度并关闭提醒窗口）
- 或结束 `javaw.exe` / `java.exe` 进程

---

## 常见问题

<details>
<summary>托盘里找不到图标？</summary>

部分 Windows 版本会把新托盘图标收进「显示隐藏的图标」折叠区，点开即可看到。日志中出现「托盘图标已安装」表示安装成功。

</details>

<details>
<summary>执行 <code>npm run dev</code> 后命令随即结束，程序在运行吗？</summary>

在运行。`npm run dev` 会在后台启动 `javaw` 并立即返回；若已有实例在运行，新进程会自动退出（单实例保护）。可查看托盘图标或 `~/.restguard/restguard.log`。

</details>

<details>
<summary>弹窗没有出现？</summary>

确认托盘菜单中的「暂停提醒」未被勾选，并查看 `~/.restguard/restguard.log` 中的调度与提醒记录（每次启动都会记录「下次提醒约在 <时间>」）。

注意两点：

- 修改配置文件后需要**重启** RestGuard，正在运行的实例不会自动读取新配置。
- 单实例保护生效时，再次执行 `npm run dev` / `run.bat` / `java -jar` 不会替换已运行的实例，新参数也不会生效；请先右键托盘图标 →「退出」，再重新启动。

</details>

<details>
<summary>PowerShell 提示禁止运行 <code>npm.ps1</code>？</summary>

这是 Windows 执行策略限制，可在 CMD 中执行，或改用 `npm.cmd run dev`。

</details>

<details>
<summary>如何设置开机自启？</summary>

将 `run.bat` 的快捷方式放入启动文件夹（`Win + R` 输入 `shell:startup`），或添加注册表项：

```bat
reg add "HKCU\Software\Microsoft\Windows\CurrentVersion\Run" /v RestGuard /t REG_SZ /d "javaw -jar D:\restguard\target\restguard.jar" /f
```

</details>

---

## License

MIT
