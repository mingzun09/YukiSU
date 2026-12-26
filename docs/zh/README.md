# YukiSU（ColorOS 17 / COUI-Kit 重构版）

<img align='right' src='../YukiSU-mini.svg' width='220px' alt="yukisu logo">

[English](../README.md) | **简体中文** | [日本語](../ja/README.md) | [Türkçe](../tr/README.md) | [Русский](../ru/README.md)

一个基于内核的 Android root 方案，基于 [`Rouyashiki/YukiSU`](https://github.com/Rouyashiki/YukiSU)（上游源自 [`SukiSU-Ultra`](https://github.com/ShirkNeko/SukiSU-Ultra)）维护，全面采用 [`COUI-Kit`](https://github.com/ItosEO/COUI-Kit) 重构为纯净 **ColorOS 17** 质感界面，接入 ColorOS 流体云实时活动并针对高刷流畅度与认证稳定性做了深度优化。

> **⚠️ 重要提示**
>
> YukiSU userspace 已**完全用 C++ 重写**（原先基于 Rust）。本分支额外全面重构了管理器 UI（移除 MD3E，统一采用 ColorOS 17 / COUI-Kit 体系）并在 CI 产出的 LKM 中内置了本仓库持久签名证书。若遇到问题，请优先在本仓库反馈，而非上游项目。

[![最新正式版](https://img.shields.io/github/v/release/mingzun09/YukiSU?label=最新正式版&logo=github)](https://github.com/mingzun09/YukiSU/releases/latest)
[![最新测试版](https://img.shields.io/badge/最新测试版-nightly.link-39C5BB.svg?logo=github)](https://nightly.link/mingzun09/YukiSU/workflows/build-manager/main)
[![协议: GPL v2](https://img.shields.io/badge/许可证-GPL%20v2-FFA500.svg?logo=gnu)](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)
[![协议: GPL v3](https://img.shields.io/badge/许可证-GPL%20v3-FFE211.svg?logo=gnu)](https://www.gnu.org/licenses/gpl-3.0.html)

## 特性

1. 基于内核的 `su` 与 root 权限管理
2. 内置 Kagami 模块挂载，支持外部 MetaModule 挂载后端与生命周期脚本
3. [App Profile](https://kernelsu.org/zh_CN/guide/app-profile.html) 与按应用控制的非 root 配置
4. 动态管理器支持，可配置除内置包名/签名路径之外的受信任管理器
5. APatch 风格的 SuperKey 认证，支持编译期密钥与 `ksud` 注入 LKM（修复 `prctl`/`ioctl` 校验链路并支持本分支持久签名直通认证）
6. ADB root、sulog、SELinux hide、模块 `init.rc` 注入等上游特性
7. 内置 YukiZygisk，基于内核的 Zygisk 实现，全面兼容 [Zygisk Next](https://github.com/Dr-TSNG/ZygiskNext) 模块
8. 基于 TSR 的 sucompat/syscall hook 基础设施
9. UTS 视图功能，支持通过修改 `uts_ns` 来进行 uname 伪装，无需编译内核
10. 集成 Kasumi 隐藏规则管理与可配置的 `su` 路径
11. Lua 插件，支持配置、日志与多个插件仓库
12. **纯净 ColorOS 17（`COUI-Kit`）管理器体验**：
    - 支持实时毛玻璃视觉模糊、流光轮廓边缘光与动态转场模糊（可在 **设置 → 更多设置 → 外观设置 → 质感视效** 自由开关与实时预览）
    - 接入 **ColorOS 流体云**，在模块/插件下载、镜像刷写与模块脚本执行时展示状态栏实时活动胶囊
    - **主页状态卡片同款 AGSL 流光光环**（移植自 [`agy-powertools`](https://github.com/WhiteBr1ck/agy-powertools)，默认关闭），支持 7 款色板（动态取色 / Gemini / 极光 / 炫彩 / 霓虹 / 主题色 / 状态色）、速度（`0.25x–2.0x`）与粗细（`25%–200%`）实时调节；其中「动态取色」优先提取自定义背景主色并支持 Android 12+ 系统壁纸 Monet 动态三原色
    - 主页运行状态卡片展示内核模式（`LKM` / `GKI`）与中文认证徽章（`签名认证` / `超级密钥`），支持静态缓存毛玻璃质感与 COUI 拖动 Q 弹动效
    - 针对 120Hz 高刷深度优化：单层共享 `CouiBackdrop` 渲染管线、底栏主标签页常驻缓存、顶栏布局重排隔离、预测性返回手势默认开启，内置 ImgPatch 镜像修补与 ramdisk 编辑器

## 兼容状态

- YukiSU 当前仅支持可加载内核模块（`CONFIG_KSU=m`），不再支持内置 `CONFIG_KSU=y`。
- YukiSU 支持 Android GKI 2.0 设备（内核 5.10+）的 LKM 模式。GKI 1.0 内核与 non-GKI 内核不被支持。
- YukiSU 仅支持 `arm64-v8a` 设备；管理器要求 Android 12（API 31）或更高版本（实时悬浮毛玻璃与原生流体云胶囊在 Android 14–16+ 启用，低版本自动优雅降级）。
- YukiZygisk 支持 `arm64-v8a` 与 `armeabi-v7a` 两种 ABI 的构建与注入。

## 安装

参见 [`guide/installation.md`](guide/installation.md)

[一次性脚本](guide/module-script.md)

模块热安装：[使用指南](guide/module-hot-install.md)

[模块 preinit](guide/module-preinit.md)

[软重启与模块清理脚本](guide/soft-reboot.md)

## 集成

参见 [`guide/how-to-integrate.md`](guide/how-to-integrate.md)

## 故障排除

1. 卸载管理器后设备卡住？
   请卸载 _com.sony.playmemories.mobile_

## 赞助

- [Anatdx](https://afd.anatdx.moe)（上游 YukiSU 维护者）
- [ShirkNeko](https://afdian.com/a/shirkneko)（SukiSU 维护者）
- [weishu](https://github.com/sponsors/tiann)（KernelSU 作者）

## 许可证

- “kernel” 目录下文件采用 [GPL-2.0-only](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)。
- 上述以外的其余部分采用 [GPL-3.0 or later](https://www.gnu.org/licenses/gpl-3.0.html)。

## 鸣谢

- [Rouyashiki/YukiSU](https://github.com/Rouyashiki/YukiSU)：上游 YukiSU 项目
- [ItosEO/COUI-Kit](https://github.com/ItosEO/COUI-Kit)：ColorOS 17 Jetpack Compose 组件与视效库
- [WhiteBr1ck/agy-powertools](https://github.com/WhiteBr1ck/agy-powertools)：流光光环着色器效果参考
- [KernelSU](https://github.com/tiann/KernelSU)：上游 KernelSU
- [KernelPatch](https://github.com/bmax121/KernelPatch)：KernelPatch 为 APatch 内核模块实现的关键部分

<details>
<summary>KernelSU 鸣谢</summary>

- [Kernel-Assisted Superuser](https://git.zx2c4.com/kernel-assisted-superuser/about/)：KernelSU 创意来源
- [Magisk](https://github.com/topjohnwu/Magisk)：强大的 root 工具
- [genuine](https://github.com/brevent/genuine/)：APK v2 签名校验
- [Diamorphine](https://github.com/m0nad/Diamorphine)：部分 rootkit 技巧

</details>
