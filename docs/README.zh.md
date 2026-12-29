<div align="center">

# Trash Removal

**100% 免费、非营利、开源的 Android 运营商预装垃圾与遥测清理工具**

[![Android CI](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml/badge.svg)](https://github.com/FreddyRamirez202/trash-removal/actions/workflows/ci.yml)
[![许可证: GPL v3](https://img.shields.io/badge/License-GPLv3-emerald.svg)](../LICENSE)
[![Android API](https://img.shields.io/badge/Android-7.0%20至%2015%2B%20(API%2024--34)-blue.svg)](#兼容性)
[![零遥测](https://img.shields.io/badge/INTERNET%20权限-无-brightgreen.svg)](#隐私保障)

**切换语言：**  
[English](../README.md) | [Español](README.es.md) | **中文 (简体)** | [हिन्दी](README.hi.md) | [العربية](README.ar.md)

</div>

---

## 项目目标
**Trash Removal** 帮助全球 Android 用户在不获取 Root 权限、不修改核心操作系统的前提下，检测、移除、冻结或恢复运营商预装垃圾软件、静默应用安装器（*Digital Turbine / DT Ignite*、*ironSource Aura / AppCloud*、*Meta App Installer*）以及不必要的厂商遥测与广告服务。

## 使命
通过一款透明、易用、**100% 免费且非营利**的开源 APK，让每个人都能轻松保护手机隐私与流畅度，不收集任何用户数据。

## 愿景
让每一部智能手机真正属于用户本人——远离运营商隐蔽广告与后台追踪，同时保持系统核心、SIM/eSIM、通话与安全机制 100% 完好无损。

---

## 隐私保障（100% 免费、非营利、零遥测）
- **零 `INTERNET` 权限：** CI 流程自动使用 `aapt2 dump permissions` 校验，确保应用无法联网上传任何信息。
- **无广告、无追踪、无付费墙：** 基于 **GNU GPL v3.0** 协议开源（Copyright © 2026）。
- **完全离线运行：** 全球运营商与遥测规则库内置于 APK 中。

## 核心系统与 SIM/eSIM 保护
Trash Removal 绝不修改 `/system` 或 `/vendor` 分区。双层 `CoreOsAllowlist`（静态 + 动态运行时检查）强制保护：
- **SIM / eSIM / 通信服务：** SIM 工具包（`com.android.stk*`、`com.hihonor.stk`、`com.huawei.stk`）、`CarrierConfig`、`eUICC`、IMS/VoLTE、拨号、短信与紧急呼叫，绝不允许选中或删除。
- **系统稳定性：** `SystemUI`、设置、包安装器、权限控制器、当前默认桌面与输入法、持久化系统进程与 RRO 资源覆盖包。

---

## 分步使用指南
1. 安装 **Trash Removal** APK，并在首页通过官方链接（官网 / Google Play / GitHub）安装 **Shizuku**。
2. 在手机开启**开发者选项 → 无线调试**，使用配对码启动 **Shizuku**。
   - **小米 / Redmi / POCO：** 请同时开启“USB 调试（安全设置）”。
   - **荣耀 / 华为（MagicOS / EMUI）：** 请开启“仅充电模式下允许 ADB 调试”，防止拔掉数据线后 Shizuku 停止。
3. 返回 **Trash Removal**，点击授权 Shizuku 并刷新状态，然后点击**扫描设备**。
4. 在执行任何操作前，可明确选择：**一键移除推荐垃圾**、**自定义保留部分应用**或**不做任何更改**。
5. 清理过程实时可视化，并受**持久化守护（Watchdog）**监控；随时可在**已保护**页面按单个、多选或一键全部撤销恢复。

## 兼容性与源码构建
支持 **Android 7.0 – 15+ (API 24–34+)**。
```bash
git clone https://github.com/FreddyRamirez202/trash-removal.git
cd trash-removal
./gradlew testDebugUnitTest assembleDebug
```

## 许可证
Copyright © 2026 FreddyRamirez202 及贡献者。采用 **GNU GPL v3.0 或更高版本**，详见 [LICENSE](../LICENSE) 与 [NOTICE](../NOTICE)。
