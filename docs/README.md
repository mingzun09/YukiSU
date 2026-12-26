# YukiSU (ColorOS 17 / COUI-Kit Edition)

<img align='right' src='YukiSU-mini.svg' width='220px' alt="yukisu logo">

**English** | [简体中文](./zh/README.md) | [日本語](./ja/README.md) | [Türkçe](./tr/README.md) | [Русский](./ru/README.md)

A kernel-based root solution for Android devices, forked from [`Rouyashiki/YukiSU`](https://github.com/Rouyashiki/YukiSU) (originally forked from [`SukiSU-Ultra`](https://github.com/ShirkNeko/SukiSU-Ultra)), featuring a completely rebuilt **ColorOS 17 (COUI-Kit)** manager UI, ColorOS Fluid Cloud live activities, and kernel/SuperKey authentication enhancements.

> **⚠️ Important Notice**
>
> YukiSU userspace has been **completely rewritten in C++** (previously based on Rust). This fork additionally rebuilds the Android Manager UI on top of [`COUI-Kit`](https://github.com/ItosEO/COUI-Kit) and ships with its own persistent release signing key embedded into CI-built LKM modules. Please report issues to this repository rather than upstream projects.

[![Latest release](https://img.shields.io/github/v/release/mingzun09/YukiSU?label=Latest%20release&logo=github)](https://github.com/mingzun09/YukiSU/releases/latest)
[![Latest nightly](https://img.shields.io/badge/Latest%20nightly-nightly.link-39C5BB.svg?logo=github)](https://nightly.link/mingzun09/YukiSU/workflows/build-manager/main)
[![License: GPL v2](https://img.shields.io/badge/License-GPL%20v2-FFA500.svg?logo=gnu)](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html)
[![License: GPL v3](https://img.shields.io/badge/License-GPL%20v3-FFE211.svg?logo=gnu)](https://www.gnu.org/licenses/gpl-3.0.html)

## Features

1. Kernel-based `su` and root permission management
2. Built-in Kagami module mounting, with support for external MetaModule mounting backends and lifecycle scripts
3. [App Profile](https://kernelsu.org/zh_CN/guide/app-profile.html) and per-app non-root configuration
4. Dynamic manager support, allowing trusted managers outside the built-in package name/signature path to be configured
5. APatch-style SuperKey authentication, supporting both compile-time keys and keys injected into the LKM by `ksud` (with stabilized `prctl`/`ioctl` verification and persistent fork manager signature recognition)
6. ADB root, sulog, SELinux hide, module `init.rc` injection, and other upstream features
7. Built-in YukiZygisk, a kernel-based Zygisk implementation, fully compatible with [Zygisk Next](https://github.com/Dr-TSNG/ZygiskNext) modules
8. TSR-based sucompat/syscall hook infrastructure
9. UTS view functionality, supporting `uname` spoofing by modifying `uts_ns` without rebuilding the kernel
10. Integrated Kasumi hide-rule management and configurable `su` paths
11. Lua plugins with configuration, logs, and support for multiple plugin repositories
12. **Pure ColorOS 17 (`COUI-Kit`) Manager UI**:
    - Real-time frosted glass visual blur, edge contour glow, and transition animation blur (customizable under **Settings → More Settings → Appearance → Visual Effects**)
    - **ColorOS Fluid Cloud** live activity capsules for module downloads, image flashing, and module action scripts
    - **Customizable AGSL Flowing Light Halo** on the Home status card (ported from [`agy-powertools`](https://github.com/WhiteBr1ck/agy-powertools)) with 7 palettes (Dynamic wallpaper/background extraction, Gemini, Aurora, Vibrant, Neon, Theme, Status), speed (`0.25x–2.0x`), and thickness (`25%–200%`), off by default
    - Home status card displaying live kernel mode (`LKM` / `GKI`) + localized auth badges, frosted glass blur, and COUI Q-bounce drag/press physics
    - High-refresh-rate (120Hz) rendering optimizations: single-FBO shared backdrop pipeline, persistent lazy-mounted primary tabs, predictive back gestures enabled by default, ImgPatch image patching, and a built-in ramdisk editor

## Compatibility Status

- YukiSU currently supports only loadable kernel modules (`CONFIG_KSU=m`) and no longer supports built-in `CONFIG_KSU=y`.
- YukiSU supports LKM mode on Android GKI 2.0 devices (kernel 5.10+). GKI 1.0 kernels and non-GKI kernels are not supported.
- YukiSU supports only `arm64-v8a` devices; the manager requires Android 12 (API 31) or later (full floating glass & Fluid Cloud capsules utilize Android 14–16+ APIs with graceful fallbacks).
- YukiZygisk supports building and injection for both the `arm64-v8a` and `armeabi-v7a` ABIs.

## Installation

See [`guide/installation.md`](guide/installation.md)

[One-shot scripts](guide/module-script.md)

Module hot installation: [guide](guide/module-hot-install.md)

[Module preinit](guide/module-preinit.md)

[Soft reboot and module cleanup scripts](guide/soft-reboot.md)

## Integration

See [`guide/how-to-integrate.md`](guide/how-to-integrate.md)

## Troubleshooting

1. Device stuck after uninstalling the manager?
   Please uninstall _com.sony.playmemories.mobile_

## Sponsor

- [Anatdx](https://afd.anatdx.moe) (maintainer of upstream YukiSU)
- [ShirkNeko](https://afdian.com/a/shirkneko) (maintainer of SukiSU)
- [weishu](https://github.com/sponsors/tiann) (author of KernelSU)

## License

- Files under the “kernel” directory are licensed under [GPL-2.0-only](https://www.gnu.org/licenses/old-licenses/gpl-2.0.en.html).
- All other parts not mentioned above are licensed under [GPL-3.0 or later](https://www.gnu.org/licenses/gpl-3.0.html).

## Credits

- [Rouyashiki/YukiSU](https://github.com/Rouyashiki/YukiSU): upstream YukiSU project
- [ItosEO/COUI-Kit](https://github.com/ItosEO/COUI-Kit): ColorOS 17 Jetpack Compose UI component & visual effect library
- [WhiteBr1ck/agy-powertools](https://github.com/WhiteBr1ck/agy-powertools): border-beam flowing light halo shader reference
- [KernelSU](https://github.com/tiann/KernelSU): upstream KernelSU
- [KernelPatch](https://github.com/bmax121/KernelPatch): KernelPatch is a key part of APatch's kernel module implementation

<details>
<summary>KernelSU credits</summary>

- [Kernel-Assisted Superuser](https://git.zx2c4.com/kernel-assisted-superuser/about/): source of the KernelSU idea
- [Magisk](https://github.com/topjohnwu/Magisk): a powerful root tool
- [genuine](https://github.com/brevent/genuine/): APK v2 signature verification
- [Diamorphine](https://github.com/m0nad/Diamorphine): some rootkit techniques

</details>
