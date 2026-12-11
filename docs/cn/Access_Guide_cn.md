# 德莱森 CGM SDK Android 接入指南

按本页步骤集成 SDK 后，App 可以登录用户、绑定或连接 CGM 设备，并接收历史和实时血糖。完整接口见 [Android API 参考](./DreisamLib_SDK_cn.md)。

<a id="环境要求"></a>

## 环境要求
- Android 8.0 / API 26 及以上。
- Android Studio、Java 17。

<a id="获取-sdk-与示例工程"></a>

## 下载 SDK 与示例工程
[下载 SDK 与示例工程](https://github.com/Dreisam/DreisamLibPro-Android)

SDK 压缩包为 `DreisamCGMDemo-xxx.zip`。`xxx` 表示版本号，请使用下载文件中的实际版本。

解压后，SDK 位于 `app/libs/DreisamCGM-xxx.aar`，示例代码位于 `app/src/`，中英文文档位于 `docs/cn/`、`docs/en/`。运行 Demo 前请按下文配置 `app/src/main/assets/license.pem`。

## 集成 SDK

<a id="_1-添加-aar-与依赖"></a>

### 添加 AAR 与依赖
将 AAR 复制到应用模块的 `libs/` 目录，在模块的 `build.gradle.kts` 中添加：

```kotlin
dependencies {
    implementation(files("libs/DreisamCGM-xxx.aar"))
    implementation("androidx.core:core-ktx:1.8.0")
    implementation("androidx.work:work-runtime-ktx:2.9.1")
    implementation("com.squareup.okhttp3:okhttp-dnsoverhttps:4.12.0") {
        isTransitive = false
    }
}
```

同一个 App 只集成一个产品的 AAR，避免同名类冲突。SDK 已包含 OkHttp / Okio，DoH 扩展按示例关闭传递依赖；App 自有的扫码、界面和数据库依赖另行配置。

<a id="_3-配置混淆"></a>

### 配置混淆
启用混淆时，在 `proguard-rules.pro` 中添加：

```text
-keep class com.dreisamlib.lib.** { *; }
```

<a id="_2-配置权限"></a>

## 配置权限
在 `AndroidManifest.xml` 中声明：

```xml
<uses-permission android:name="android.permission.BLUETOOTH" />
<uses-permission android:name="android.permission.BLUETOOTH_ADMIN" />
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
<uses-permission android:name="android.permission.ACCESS_COARSE_LOCATION" />
<uses-permission
    android:name="android.permission.BLUETOOTH_SCAN"
    android:usesPermissionFlags="neverForLocation" />
<uses-permission android:name="android.permission.BLUETOOTH_CONNECT" />
<uses-permission android:name="android.permission.INTERNET" />
<uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
```

声明后还需要申请运行时权限。Android 11 及以下扫描蓝牙时，还需开启手机定位。后台扫描、通知和前台服务配置可参考 示例工程。

<a id="准备接入参数"></a>

## 准备接入参数
| 参数 | 获取方式 | 使用位置 |
| --- | --- | --- |
| `license` | 向 Dreisam 申请，必须与 App 的 `applicationId` 匹配 | 初始化 SDK |
| `region` | 由 Dreisam 提供当前应用的区域编码 | 登录 SDK |
| `accessToken` | 由合作方服务端调用 Partner API 的 [用户 Token 接口](https://gitcode.com/dreisamtech/dreisam-docs/blob/main/apps/sdkpro/src/cn/api/interface-documentation.md)，将返回的 `data.access_token` 下发给 App | 登录 SDK |
| `deviceSn` | 扫描设备二维码，获取完整设备序列号 | 绑定设备 |

`license` 是应用授权，`accessToken` 是用户登录凭证，两者不能混用。`app_secret` 由合作方服务端保管，App 不需要配置。

<a id="_4-初始化与数据接入"></a>

## 初始化 SDK
在 `Application.onCreate()` 的主线程调用一次。

将 Dreisam 签发、与应用 `applicationId` 匹配的完整授权原文保存到 `app/src/main/assets/license.pem`，替换 `REPLACE_WITH_YOUR_SDK_LICENSE` 占位内容。文件使用 UTF-8，无需再次编码或添加 BEGIN/END 标记。`AssetLicense` 是 Demo 的 Kotlin 文件读取工具，不属于 SDK API；Java 示例需导入 `com.dreisamlib.demo.utils.AssetLicense` 并调用 `AssetLicense.INSTANCE.read(this)`，Kotlin 中使用 `AssetLicense.read(this)`。SDK 初始化仍接收读取后的字符串。

```java
// Application.onCreate()
DreisamLib.preInit(this);
DreisamLibBuilder builder = new DreisamLibBuilder();
builder.setHideLog(false);
String license = AssetLicense.INSTANCE.read(this);
DreisamLib.initSDK(license, builder);
```

下面的代码在初始化之后调用。示例使用 Java；示例所需的 SDK 类位于 `com.dreisamlib.lib` 包中。

<a id="调用顺序"></a>

## 注册回调
SDK 初始化后，先注册日志、连接状态、历史血糖和实时血糖回调，再登录、连接或绑定设备。

```java
IDreisamConnectManager manager = DreisamLib.getConnectManage();

manager.setConnectLog((state, msg) -> Log.d("CGM", msg));
manager.connectListener(new OnConnectListener() {
    @Override
    public void onConnectSuccess() {
        Log.d("CGM", "Device connected");
    }

    @Override
    public void onConnectState(DreisamConnectEnum state) {
        Log.d("CGM", "Connection state: " + state);
    }

    @Override
    public void onConnectFail(DreisamConnectEnum state) {
        Log.e("CGM", "Connection error: " + state);
    }
});
manager.realTimeDataCallBack(data -> {
    // 接收单条实时血糖。
    Log.d("CGM", data.printMessage());
});
manager.setSyncDatasListener(new OnSyncDatasCallBack() {
    @Override
    public void onSyncStart(int totalCount) {}

    @Override
    public void onSyncProgress(int progress) {}

    @Override
    public void onSyncComplete(boolean success, List<DreisamGlucoseModel> datas) {
        // 处理历史血糖；datas 可能为空列表。
        for (DreisamGlucoseModel data : datas) {
            Log.d("CGM", data.printMessage());
        }
    }
});
```

更新 UI 时切换到主线程。正常情况下，实时血糖数据约 3 分钟返回一条；收到数据回调表示 App 已拿到数据，不代表云端上传完成。

<a id="登录并连接设备"></a>

## 登录并连接设备

**一个 `accessToken` 同时只能绑定、连接一台设备。Demo 未实现单点登录控制或多端互斥；每位开发者应使用独立 token，勿让多个开发者或多个 Demo 实例同时共用同一 token。**
把准备好的 `region`、`accessToken` 传入登录接口。登录成功后，用 `hasAvailableDevice` 判断下一步：

- `true`：已有可用设备，调用 `connectDevice()`。
- `false`：引导用户扫码，取得完整 `deviceSn` 后绑定。

```java
manager.checkPreConditions((granted, missingPermissions) -> {
    if (!granted) {
        // 申请 missingPermissions 中的权限，授权后重新执行本段。
        return;
    }
    manager.login(region, accessToken, new OnLoginListener() {
        @Override
        public void loginSucc(boolean hasAvailableDevice, DrisamDeviceModel device) {
            if (hasAvailableDevice) {
                manager.connectDevice();
            } else {
                // 引导用户扫码，取得 deviceSn 后执行下一步绑定。
            }
        }

        @Override
        public void loginFail(int code, String msg) {
            Log.e("CGM", "Login failed: " + code + ", " + msg);
        }
    });
});
```

<a id="首次绑定设备"></a>

## 绑定设备
在登录成功后调用。绑定成功已包含设备连接，无需再次调用 `connectDevice()`：

```java
manager.bindDevice(deviceSn, new OnBindListener() {
    @Override
    public void onBinding(DreisamBindingEnum state) {}

    @Override
    public void onBindSuccess(DrisamDeviceModel device) {
        // 绑定已包含连接；在上面注册的数据回调中接收血糖。
    }

    @Override
    public void onBindFail(int code, String msg) {
        Log.e("CGM", "Binding failed: " + code + ", " + msg);
    }
});
```

<a id="处理断连和退出"></a>

## 处理异常与退出登录
| 场景 | 处理方式 |
| --- | --- |
| 意外断连 | SDK 自动尝试重连；保持蓝牙开启并授予所需权限，可按需调用 `startHeartbeat()` |
| 临时停止连接 | 调用 `disconnect()`；恢复时调用 `connectDevice()` |
| 切换账号或退出登录 | 调用 `logout()`；不再需要心跳时另行调用 `stopHeartbeat()` |
| `LACK_PERMISSION` | App 蓝牙无权限 |
| Token 无效 | 在连接状态回调收到 `TOKEN_INVALID` 后，向合作方服务端获取新 Token，再次登录 |
| 永久停止使用当前设备 | 调用 `finishDevice(...)`；成功后设备不能继续使用，不用于普通断连 |

连接状态和错误的完整说明见 [连接状态监听](./DreisamLib_SDK_cn.md#_3-5-5-连接状态监听)。

<a id="接入验证"></a>

## 验证接入结果
1. 首次登录时能够扫码绑定，已有设备的用户能够直接连接。
2. 能收到历史同步与实时数据；无数据时 App 不报错。
3. 血糖值单位为 `mmol/L`；`createTime`、`saveTime` 单位为 Unix 秒，显示日期时先乘 `1000L` 转为毫秒。
4. 关闭蓝牙、撤销权限或 Token 失效后，App 能提示用户并在恢复条件后继续使用。
