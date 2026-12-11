# Dreisam CGM SDK Android Integration Guide

Follow this page to log in a user, bind or connect a CGM device, and receive historical and real-time glucose data. See the [Android API Reference](./DreisamLib_SDK_en.md) for all interfaces.

<a id="requirements"></a>

## Requirements
- Android 8.0 / API 26 or later.
- Android Studio and Java 17.

<a id="sdk-and-sample-project"></a>

## Download the SDK and Sample Project
[Download the SDK and Sample Project](https://github.com/Dreisam/DreisamLibPro-Android)

The SDK archive is `DreisamCGMDemo-xxx.zip`. Replace `xxx` with the version in your downloaded filename.

The AAR is in `app/libs/DreisamCGM-xxx.aar`, source code is in `app/src/`, and Chinese/English documentation is in `docs/cn/` and `docs/en/`. Before running the Demo, configure `app/src/main/assets/license.pem` as described below.

## Integrate the SDK

<a id="_1-add-the-aar-and-dependencies"></a>

### Add the AAR and Dependencies
Copy the AAR to your application module's `libs/` directory and add the following to its `build.gradle.kts`:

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

Include only one product AAR in an app to avoid duplicate classes. The SDK bundles OkHttp / Okio; disable transitive dependencies for DoH as shown. Configure your app's scanning, UI, and database dependencies separately.

<a id="_3-configure-proguard"></a>

### Configure ProGuard
When using code shrinking, add this to `proguard-rules.pro`:

```text
-keep class com.dreisamlib.lib.** { *; }
```

<a id="_2-configure-permissions"></a>

## Configure Permissions
Declare these permissions in `AndroidManifest.xml`:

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

Also request runtime permissions. Bluetooth scanning on Android 11 and earlier requires location services to be enabled. See the sample project for background scanning, notifications, and foreground services.

<a id="prepare-integration-parameters"></a>

## Prepare Integration Parameters
| Parameter | Source | Usage |
| --- | --- | --- |
| `license` | Request from Dreisam, matching your app's `applicationId` | SDK initialization |
| `region` | Obtain the region code for your application from Dreisam | SDK login |
| `accessToken` | Your backend calls the platform [User Token endpoint](https://gitcode.com/dreisamtech/dreisam-docs/blob/main/apps/sdkpro/src/en/api/interface-documentation.md) and delivers `data.access_token` to the app | SDK login |
| `deviceSn` | Scan the device QR code for the full serial number | Device binding |

The `license` authorizes your application; `accessToken` authenticates a user. Keep `app_secret` on your backend; it is not an app configuration value.

<a id="_4-initialization-and-data-integration"></a>

## Initialize the SDK
Call once on the main thread in `Application.onCreate()`.

Save the full license issued by Dreisam for your application's `applicationId` as UTF-8 text in `app/src/main/assets/license.pem`, replacing `REPLACE_WITH_YOUR_SDK_LICENSE`. Do not re-encode it or add BEGIN/END markers. `AssetLicense` is the Demo's Kotlin file reader, not an SDK API. In Java, import `com.dreisamlib.demo.utils.AssetLicense` and call `AssetLicense.INSTANCE.read(this)`; in Kotlin, use `AssetLicense.read(this)`. SDK initialization still takes the loaded string.

```java
// Application.onCreate()
DreisamLib.preInit(this);
DreisamLibBuilder builder = new DreisamLibBuilder();
builder.setHideLog(false);
String license = AssetLicense.INSTANCE.read(this);
DreisamLib.initSDK(license, builder);
```

Run the following snippets after initialization. The SDK classes used below are in the `com.dreisamlib.lib` package.

<a id="call-order"></a>

## Register Callbacks
After initialization, register log, connection state, historical glucose, and real-time glucose callbacks before logging in, connecting, or binding.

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
    // Receive one real-time glucose record.
    Log.d("CGM", data.printMessage());
});
manager.setSyncDatasListener(new OnSyncDatasCallBack() {
    @Override
    public void onSyncStart(int totalCount) {}

    @Override
    public void onSyncProgress(int progress) {}

    @Override
    public void onSyncComplete(boolean success, List<DreisamGlucoseModel> datas) {
        // Process history; datas may be an empty list.
        for (DreisamGlucoseModel data : datas) {
            Log.d("CGM", data.printMessage());
        }
    }
});
```

Dispatch UI updates to the main thread. Real-time readings normally arrive about every 3 minutes. Receiving a callback means the app has data; it does not confirm a cloud upload.

<a id="log-in-and-connect"></a>

## Log In and Connect

**One `accessToken` can be bound to and connected to only one device at a time. The Demo does not enforce a single login session or prevent concurrent sessions. Each developer must use a separate token; do not share it across developers or concurrent Demo instances.**
Pass the prepared `region` and `accessToken` to login. On success, check `hasAvailableDevice`:

- `true`: call `connectDevice()` for the existing device.
- `false`: guide the user to scan, then bind with the full `deviceSn`.

```java
manager.checkPreConditions((granted, missingPermissions) -> {
    if (!granted) {
        // Request missingPermissions, then run this block again after authorization.
        return;
    }
    manager.login(region, accessToken, new OnLoginListener() {
        @Override
        public void loginSucc(boolean hasAvailableDevice, DrisamDeviceModel device) {
            if (hasAvailableDevice) {
                manager.connectDevice();
            } else {
                // Ask the user to scan, then use deviceSn in the binding step below.
            }
        }

        @Override
        public void loginFail(int code, String msg) {
            Log.e("CGM", "Login failed: " + code + ", " + msg);
        }
    });
});
```

<a id="bind-the-first-device"></a>

## Bind a Device
Call after successful login. Binding already includes connection; do not call `connectDevice()` again:

```java
manager.bindDevice(deviceSn, new OnBindListener() {
    @Override
    public void onBinding(DreisamBindingEnum state) {}

    @Override
    public void onBindSuccess(DrisamDeviceModel device) {
        // Binding includes connection; receive glucose in the callbacks registered above.
    }

    @Override
    public void onBindFail(int code, String msg) {
        Log.e("CGM", "Binding failed: " + code + ", " + msg);
    }
});
```

<a id="handle-disconnection-and-logout"></a>

## Handle Errors and Log Out
| Scenario | Action |
| --- | --- |
| Unexpected disconnection | The SDK attempts reconnection. Keep Bluetooth enabled and permissions granted; use `startHeartbeat()` as needed |
| Pause a connection | Call `disconnect()`; call `connectDevice()` to resume |
| Switch accounts or log out | Call `logout()`; separately call `stopHeartbeat()` when heartbeat checks are no longer needed |
| `LACK_PERMISSION` | App has no Bluetooth permission |
| Invalid Token | On `TOKEN_INVALID` in the connection state callback, obtain a new Token from your backend and log in again |
| Permanently stop using a device | Call `finishDevice(...)`. The device cannot be used afterward; do not use this for normal disconnection |

See [Connection Listener](./DreisamLib_SDK_en.md#_3-5-5-connection-listener) for connection states and errors.

<a id="integration-verification"></a>

## Verify the Integration
1. A new user can scan and bind; a user with an existing device can connect directly.
2. History and real-time callbacks work, including empty-data handling.
3. Glucose uses `mmol/L`. `createTime` and `saveTime` are Unix seconds; multiply by `1000L` before formatting them as milliseconds.
4. The app handles Bluetooth disabled, missing permissions, and invalid Tokens, and can resume after these conditions are resolved.
