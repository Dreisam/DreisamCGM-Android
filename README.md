# DreisamCGMDemo

德莱森 CGM SDK / Dreisam CGM SDK

[中文说明](#中文说明) · [English](#english)

## 中文说明

### 产品信息

- 产品名称：德莱森 CGM SDK
- 产品标识：`dreisam-cgm`
- SDK 库文件：`DreisamCGM-xxx.aar`

本文使用 `xxx` 作为 SDK 及交付包版本占位，集成时以工程中实际交付的文件名为准。

### 打开工程

1. 使用 Android Studio 打开当前目录。
2. 使用 Java 17，并安装工程构建配置要求的 Android SDK。
3. 按下面的说明配置 `license.pem`。
4. 使用 Android Studio 构建调试包，或在工程根目录运行：

```bash
./gradlew :app:assembleDebug
```

### 配置 SDK 授权文件

将开发平台签发、且与本工程 `applicationId` 匹配的 SDK 授权原文，保存到：

```text
app/src/main/assets/license.pem
```

交付文件仅包含 `REPLACE_WITH_YOUR_SDK_LICENSE` 占位内容，不含可用授权。请替换为自己的授权原文，使用 UTF-8 编码。文件直接保存现有授权内容，无需再次 Base64 编码或添加 BEGIN/END 标记；允许换行、格式空白及 UTF-8 BOM。

Demo 通过 `AssetLicense` 读取文件，将读取结果传入现有 SDK 初始化接口。授权内容不在代码中硬编码、不通过页面输入，也不保存到 SharedPreferences。文件缺失、为空或格式不正确时，Demo 会提示并停止登录或连接流程。授权有效性及应用匹配由 SDK 校验。

### SDK 登录 Token

登录区域参数 `region` 请在对接时向平台确认；`accessToken` 使用平台 API 返回的 `access_token`，获取方式详见 [平台 API 接口文档](https://gitcode.com/dreisamtech/dreisam-docs/blob/main/apps/sdkpro/src/cn/api/interface-documentation.md)。

**使用限制：一个 `accessToken` 同时只能绑定、连接一台设备。Demo 未实现单点登录控制或多端互斥，每位开发者应单独获取并使用自己的 token，请勿让多个开发者或多个 Demo 实例同时共用同一个 token，以免产生绑定或连接冲突。**

### 使用提示

- 通知权限被拒绝时仍可登录和连接，通知栏中将不显示血糖更新。
- “结束设备使用”会结束服务端使用周期，成功后设备不可继续使用；不要将其用作普通断开。
- 血糖单位为 mmol/L；列表中的“连续序号”对应 `sequenceNumber`。
- 本 Demo 隐藏“More Data”入口。

### 工程与文档

- `app/src/main/`：Demo 源码、资源及授权文件。
- `app/libs/`：当前产品的 SDK AAR。应用只集成所选产品的一个 AAR。
- [中文接入指南](docs/cn/Access_Guide_cn.md)
- [中文 API 文档](docs/cn/DreisamLib_SDK_cn.md)
- [英文接入指南](docs/en/Access_Guide_en.md)
- [英文 API 文档](docs/en/DreisamLib_SDK_en.md)

### 应用签名

调试构建使用本机 Android 默认调试签名，工程不附带签名密钥。发布应用前，请配置并使用自己的发布签名。`local.properties` 由 Android Studio 在本机生成，不随工程交付。

## English

### Product Information

- Product name: Dreisam CGM SDK
- Product ID: `dreisam-cgm`
- SDK library: `DreisamCGM-xxx.aar`

This document uses `xxx` as the SDK and distribution version placeholder. Use the actual filename supplied in the project when integrating.

### Open the Project

1. Open this directory in Android Studio.
2. Use Java 17 and install the Android SDK required by the project's build configuration.
3. Configure `license.pem` as described below.
4. Build a debug package in Android Studio, or run the following from the project root:

```bash
./gradlew :app:assembleDebug
```

### Configure the SDK Authorization File

Save the original SDK license issued by the development platform for this project's `applicationId` to:

```text
app/src/main/assets/license.pem
```

The delivered file contains only `REPLACE_WITH_YOUR_SDK_LICENSE`, not a usable license. Replace it with your own license content and save it as UTF-8 text. Store the existing authorization content directly, without additional Base64 encoding or BEGIN/END markers. Line breaks, formatting whitespace, and a UTF-8 BOM are accepted.

The Demo reads the file through `AssetLicense` and passes the result to the existing SDK initializer. Authorization is not hardcoded, entered on screen, or saved in SharedPreferences. A missing, empty, or malformed file displays a message and stops the login or connection flow. The SDK validates license authenticity and application matching.

### SDK Login Token

Confirm the login `region` with the platform during onboarding. Use the platform API's `access_token` as `accessToken`. See the [platform API reference](https://gitcode.com/dreisamtech/dreisam-docs/blob/main/apps/sdkpro/src/en/api/interface-documentation.md) for how to obtain it.

**Usage restriction: one `accessToken` can be bound to and connected to only one device at a time. The Demo does not enforce a single login session or prevent concurrent sessions. Each developer must obtain and use a separate token. Do not share the same token across developers or concurrent Demo instances, as this may cause binding or connection conflicts.**

### Usage Notes

- Denying notification permission does not block login or connection; glucose updates will not appear in the notification drawer.
- Ending device use terminates its server-side usage cycle. After success, the device can no longer be used. Do not use this for a temporary disconnection.
- Glucose is displayed in mmol/L. The Sequence column corresponds to `sequenceNumber`.
- The More Data entry is hidden in this Demo.

### Project and Documentation

- `app/src/main/`: Demo source code, resources, and authorization file.
- `app/libs/`: SDK AAR for the current product. Integrate only one AAR for the selected product.
- [Chinese integration guide](docs/cn/Access_Guide_cn.md)
- [Chinese API reference](docs/cn/DreisamLib_SDK_cn.md)
- [English integration guide](docs/en/Access_Guide_en.md)
- [English API reference](docs/en/DreisamLib_SDK_en.md)

### Application Signing

Debug builds use the local default Android debug signing key; no signing key is included in the project. Configure your own release signing before distribution. Android Studio generates `local.properties` locally; this file is not distributed.
