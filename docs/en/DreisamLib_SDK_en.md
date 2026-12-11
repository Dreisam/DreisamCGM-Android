# Dreisam CGM SDK Android API Reference

<a id="_1-overview"></a>

## Overview
Dreisam CGM SDK provides user login, device binding, Bluetooth connections, glucose synchronization, and logging callbacks. It manages one device for the current user. This document describes the public APIs and integration flow.

<a id="_2-initialization"></a>

## Initialization
<a id="_2-1-pre-initialization"></a>

### Pre-initialization
Call on the main thread in `Application.onCreate()`. This step does not collect device information.

**Usage**

```java
public static void preInit(Application context)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `context` | `Application` | Yes | Host Application instance |

<a id="_2-2-sdk-initialization"></a>

### Initialize the SDK
Call `preInit()` before `initSDK()`, then use the connection management interfaces.

**Usage**

```java
public static void initSDK(String license, DreisamLibBuilder builder)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `license` | `String` | Yes | SDK license string issued by the development platform; it must match the application package name and is distinct from the server app_id and user Token |
| `builder` | `DreisamLibBuilder` | Yes | Initialization configuration |

Save the full license issued by Dreisam for your application's `applicationId` as UTF-8 text in `app/src/main/assets/license.pem`, replacing `REPLACE_WITH_YOUR_SDK_LICENSE`. Do not re-encode it or add BEGIN/END markers. `AssetLicense` is the Demo's Kotlin file reader, not an SDK API. In Java, import `com.dreisamlib.demo.utils.AssetLicense` and call `AssetLicense.INSTANCE.read(this)`; in Kotlin, use `AssetLicense.read(this)`. SDK initialization still takes the loaded string.

```java
DreisamLib.preInit(this); // In Application.onCreate()
DreisamLibBuilder builder = new DreisamLibBuilder();
builder.setHideLog(false);
String license = AssetLicense.INSTANCE.read(this);
DreisamLib.initSDK(license, builder);
```

<a id="_2-3-initialization-configuration-dreisamlibbuilder"></a>

### Initialization Configuration (DreisamLibBuilder)
| Method | Description |
| --- | --- |
| `setHideLog(boolean hideLog)` | Whether to hide logs; defaults to `true`. Set to `false` for debugging |
| `isHideLog()` | Get the log hiding setting |

<a id="_2-4-public-entry-point-and-version"></a>

### Get the Connection Manager
Obtain the connection manager after initialization. Use `manager` for subsequent login, device operations, and callback registration.

**Usage**

```java
public static IDreisamConnectManager getConnectManage()
```

```java
IDreisamConnectManager manager = DreisamLib.getConnectManage();
```

<a id="sdk-version"></a>

### Get the SDK Version
**Usage**

```java
public static String getVersionName()
```

**Return Value**: SDK version string prefixed with `DreisamLib_Android_V`.

<a id="_3-1-connection-precondition-check"></a>

### Connection Precondition Check
Check current Bluetooth permissions and report the result through the callback. The application must request missing permissions and check again after authorization. Login and binding report authentication results through their own callbacks.

**Usage**

```java
void checkPreConditions(OnPreCheckListener listener)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `listener` | `OnPreCheckListener` | Yes | Permission check listener |

**Callbacks**

| Callback | Description |
| --- | --- |
| `onSystemPermissionChanged(boolean granted, List<String> missingPermissions)` | Whether all permissions are granted, and the list of missing permissions |

<span id="_4-usage-example"></span>
<span id="read-the-license-file"></span>
<span id="application-initialization"></span>
<span id="activity-integration"></span>

<a id="_3-core-interfaces"></a>

## User Login
<a id="_3-2-login"></a>

### Log In
Associate the user platform Token with the region and retrieve the user's available device.

`accessToken` is the `access_token` returned by the platform API. See the [platform API reference](https://gitcode.com/dreisamtech/dreisam-docs/blob/main/apps/sdkpro/src/en/api/interface-documentation.md) for how to obtain it.

**One `accessToken` can be bound to and connected to only one device at a time. The Demo does not enforce a single login session or prevent concurrent sessions. Each developer must use a separate token; do not share it across developers or concurrent Demo instances.**

**Usage**

```java
void login(String region, String accessToken, OnLoginListener listener)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `region` | `String` | Yes | Region code provided by Dreisam for this application |
| `accessToken` | `String` | Yes | The platform API's `data.access_token`, supplied to the app by your backend |
| `listener` | `OnLoginListener` | Yes | Login result listener |

**Callbacks**

| Callback | Description |
| --- | --- |
| `loginSucc(boolean hasAvailableDevice, DrisamDeviceModel deviceInfoModel)` | Login succeeded; call `connectDevice()` if a device is available, otherwise guide the user through binding |
| `loginFail(int code, String msg)` | Login failed, with an error code and message |

On an ordinary network failure, the SDK may return login success using an unexpired local device cache. Login success does not mean Bluetooth is connected.

<a id="_3-3-logout"></a>

### Log Out
Exit the SDK login state, release device connections, and clear SDK local user caches and glucose data. This does not unbind the device on the server or end its usage. Use when switching accounts; simply leaving a screen should not log out. Also call `stopHeartbeat()` if background heartbeat scheduling is no longer needed.

**Usage**

```java
void logout()
```

<a id="device-binding"></a>

## Device Binding
<a id="_3-4-device-binding"></a>

### Bind a Device
After login, pass the full device ID from its QR code. The SDK handles device connection and device binding; the application does not need to submit a separate server binding request.

**Usage**

```java
void bindDevice(String deviceSn, OnBindListener listener)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `deviceSn` | `String` | Yes | Full device ID from the device QR code |
| `listener` | `OnBindListener` | Yes | Binding listener |

**Callbacks**

| Callback | Description |
| --- | --- |
| `onBindFail(int code, String msg)` | Binding failed |
| `onBindSuccess(DrisamDeviceModel deviceInfoModel)` | Device binding succeeded; no additional `connectDevice()` call is needed |
| `onBinding(DreisamBindingEnum bindingCode)` | Binding progress state |

See [DreisamBindingEnum](#dreisambindingenum) for values.

Register connection, synchronization, and real-time listeners before binding. Use `onBindSuccess()` to determine binding success.

Starting a new binding disconnects the previous device while retaining synchronized data and registered listeners. Once a binding request is submitted, wait for its result before starting another. Duplicate requests receive a failure callback.

<a id="cancel-an-in-progress-binding"></a>

### Cancel Binding
This does not unbind the device on the server or end its usage.

**Usage**

```java
boolean cancleBindDevice()
```

- `true`: an unsubmitted binding was canceled and its connection released, or there is no active binding.
- `false`: the binding has entered `BINDTING` / formal request submission. The original request continues; the host should keep handling its result.

<a id="_3-5-device-connection-management"></a>

## Device Connection
<a id="_3-5-1-connect"></a>

### Connect a Device
After successful login with an available device, connect to the current user's device without supplying an ID. Bind first if no device is available. Do not call connect repeatedly during binding.

**Usage**

```java
void connectDevice()
```

The SDK automatically attempts reconnection after unexpected disconnections. Keep Bluetooth enabled, grant the required permissions, and start heartbeat checks as needed. Background recovery timing depends on Android scheduling.

<a id="_3-5-2-check-connection-state"></a>

### Check Connection State
Returns `true` when Bluetooth is connected and `false` otherwise. Receive glucose data through synchronization and real-time callbacks.

**Usage**

```java
boolean isDeviceConnected()
```

<a id="_3-5-3-disconnect-manually"></a>

### Disconnect Manually
Disconnect the current device and pause automatic reconnection while retaining local glucose data. Call `connectDevice()` explicitly to resume. During binding, this attempts cancellation with the same limits as `cancleBindDevice()`.

**Usage**

```java
void disconnect()
```

<a id="_3-5-4-end-device-usage"></a>

### Permanently End Device Use
Ask the server to end the current device's usage cycle. After success, the device can no longer be used; the SDK clears connections, device caches, and local glucose data. Results are delivered through `succ(Boolean)` or `fail(int, String)`. Do not use this for an ordinary disconnection.

**Usage**

```java
void finishDevice(ValueCallBack<Boolean> valueCallBack)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `valueCallBack` | `ValueCallBack<Boolean>` | Yes | Termination result callback; handle success and failure |

<a id="_3-5-5-connection-listener"></a>

### Connection State Callback
See [DreisamConnectEnum](#dreisamconnectenum) for values.

**Usage**

```java
void connectListener(OnConnectListener onConnectListener)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `onConnectListener` | `OnConnectListener` | Yes | Connection progress and error listener |

**Callbacks**

| Callback | Description |
| --- | --- |
| `onConnectFail(DreisamConnectEnum state)` | Connection failure or error reason |
| `onConnectState(DreisamConnectEnum state)` | Connection progress and business state changes |
| `onConnectSuccess()` | Connection success indication; glucose is delivered through data callbacks when available |

`onConnectSuccess()` is a connection indication and should not be the sole check for current Bluetooth state or glucose availability. Call `isDeviceConnected()` for the current Bluetooth state, and handle synchronization and real-time callbacks to receive glucose data.

<a id="_3-5-6-destroy-connections-and-local-data"></a>

### Destroy Connections and Local Data
Stop device connections and clear device caches and SDK local glucose data. Use only when data cleanup is required. Use `disconnect()` for a temporary disconnection and `logout()` for account exit. Call `stopHeartbeat()` separately to stop background heartbeat checks.

**Usage**

```java
void destroyConnect()
```

<a id="_3-6-heartbeat-checks"></a>

### Heartbeat Checks
**Usage**

```java
void startHeartbeat()
void stopHeartbeat()
```

`startHeartbeat()` schedules connection checks at approximately five-minute intervals to support recovery from connection and data reception issues. Actual timing depends on Android background restrictions. Manually disconnected devices are excluded from automatic reconnection.

`stopHeartbeat()` stops this scheduling without disconnecting, deleting data, or logging out. This interface maintains connections and does not determine the real-time glucose callback interval.

<a id="_3-7-data-interaction"></a>

## Data Callbacks
<a id="_3-7-1-history-synchronization-listener"></a>

### Historical Glucose Callbacks
Warmup output depends on license permissions, and synchronization callbacks may not be delivered during warmup. A completed round may return an empty list. Update the UI using the data actually returned.

**Usage**

```java
void setSyncDatasListener(OnSyncDatasCallBack callBack)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `callBack` | `OnSyncDatasCallBack` | Yes | History synchronization listener |

**Callbacks**

| Callback | Description |
| --- | --- |
| `onSyncStart(int totalCount)` | A history synchronization round starts, with the number of records to synchronize |
| `onSyncProgress(int progress)` | Progress from 0 to 100 |
| `onSyncComplete(boolean success, List<DreisamGlucoseModel> datas)` | Round completion with glucose data from this round; the list may be empty |

`success` describes the result of the data synchronization round, rather than cloud upload status. Process the returned data and log in again when `TOKEN_INVALID` is received.

The SDK filters newly received glucose records using the valid usage period configured by the license. New records beyond the cutoff are excluded from normal delivery. History synchronization may still return records within the valid period; display them according to their timestamps.

Receive glucose history through this listener and retain the received data in the application as needed.

<a id="_3-7-2-real-time-data-listener"></a>

### Real-time Glucose Callback
Under normal conditions, real-time data is delivered approximately every three minutes. Actual timing depends on the device connection, data synchronization, and license permissions.

**Usage**

```java
void realTimeDataCallBack(OnAnalzeDatatListener listener)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `listener` | `OnAnalzeDatatListener` | Yes | Real-time glucose listener |

**Callbacks**

| Callback | Description |
| --- | --- |
| `analzeData(DreisamGlucoseModel data)` | Real-time glucose data |

<a id="_3-7-4-get-latest-local-glucose"></a>

### Get the Latest Local Glucose Record
Return the current device's latest saved glucose allowed by the license without initiating Bluetooth reads, history synchronization, or network requests. License output permissions still apply.

**Usage**

```java
void getLatestGlucose(ValueCallBack<DreisamGlucoseModel> callBack)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `callBack` | `ValueCallBack<DreisamGlucoseModel>` | Yes | Latest local glucose result callback |

**Callbacks**

| Callback | Description |
| --- | --- |
| `succ(DreisamGlucoseModel data)` | Latest local glucose |
| `fail(-1000, String msg)` | SDK is not initialized; complete initialization first |
| `fail(-1101, String msg)` | Initial data is loading; refresh after synchronization or real-time data callbacks |
| `fail(-1102, String msg)` | No data is available to return |

<a id="_3-9-set-glucose-thresholds"></a>

### Set the Glucose Target Range
Set thresholds after login and initiating a device connection. Values must satisfy `targetLow >= 0` and `targetHigh > targetLow`. Returns `true` on success; returns `false` if not logged in, values fail validation, or a device connection context has not been established.

**Usage**

```java
boolean setTargetValue(float targetHigh, float targetLow)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `targetHigh` | `float` | Yes | High glucose threshold, mmol/L |
| `targetLow` | `float` | Yes | Low glucose threshold, mmol/L |

<a id="_3-8-logging"></a>

## Log Callbacks
### Register Log Callbacks

Register after initialization and before login or connection. Record the log reception time in the host to correlate initialization, scanning, connection, synchronization, and upload events.

**Usage**

```java
void setConnectLog(OnConnectLogListener onConnectLogListener)
```

**Parameters**

| Parameter | Type | Required | Description |
| --- | --- | --- | --- |
| `onConnectLogListener` | `OnConnectLogListener` | Yes | SDK log listener |

**Callbacks**

| Callback | Description |
| --- | --- |
| `onConnectLog(int state, String msg)` | SDK connection and business logs, with a log status code and message |

<a id="data-models"></a>

## Data Models
The following models carry device details and glucose data. Glucose timestamps use Unix seconds; device activation, binding, and end timestamps use Unix milliseconds. Use the units documented for each field.

<a id="device-model-drisamdevicemodel"></a>

### DrisamDeviceModel (device information)
| Field | Type | Description |
| --- | --- | --- |
| `deviceSn` | `String` | Full device serial number |
| `activatedAt` | `long` | Activation timestamp, Unix milliseconds |
| `boundAt` | `long` | Binding timestamp, Unix milliseconds |
| `estimatedEndAt` | `long` | Estimated end timestamp, Unix milliseconds |
| `partnerId` | `String` | Partner/channel distributor ID |
| `status` | `int` | 0 unbound, 1 bound, 2 activated, 3 ended |

Device timestamps use Unix milliseconds. A value of `0` indicates that time information is unavailable. Use `hasAvailableDevice` to determine device availability.

<a id="_3-7-3-glucose-model-dreisamglucosemodel"></a>

### DreisamGlucoseModel (glucose data)
| Field | Type | Description |
| --- | --- | --- |
| `createTime` | `Long` | Glucose timestamp, Unix seconds |
| `saveTime` | `Long` | Storage timestamp, Unix seconds |
| `sequenceNumber` | `Int` | SDK continuous record sequence |
| `glucose` | `Float` | Glucose value, mmol/L |
| `targetLevel` | `Int` | 0 normal, -5 low, 5 high |
| `trend` | `Int` | 1 stable, 5 rising, 10 falling, 15 rising rapidly, 20 falling rapidly |

Java accesses properties through getters such as `getCreateTime()`, `getSequenceNumber()`, and `getGlucose()`. `sequenceNumber` represents the continuous sequence of SDK data records.

`printMessage()` returns a formatted glucose information string. To display a measurement time, multiply `getCreateTime()` by `1000L` to obtain milliseconds and format it in the host.

<a id="error-handling"></a>

## States and Error Codes
### DreisamBindingEnum

| Value | Description |
| --- | --- |
| `CHEACKING` | `Checking` |
| `SCANTING` | `Scanning` |
| `CONNECTING` | Connecting over Bluetooth |
| `INTERACTING` | Connected and exchanging device information |
| `BINDTING` | Device binding in progress |

### DreisamConnectEnum

| Value | Description |
| --- | --- |
| `AUTHENTICATION_FAIL` | Device authentication failed |
| `LACK_PERMISSION` | App has no Bluetooth permission |
| `DEVICE_CONNECTING` | Connecting or recovering the connection |
| `SHOW_CONNECTING` | Show a connecting indication, typically when the latest data is stale and the device is not connected |
| `BLE_OFF` | Bluetooth is off |
| `NO_AVAILABLE_DEVICE` | No available device |
| `TOKEN_INVALID` | Invalid Token; handle login renewal |
| `DEVICE_FINISH` | Device usage has ended |
| `DEVICE_DISCONNECT` | Failure state related to a disconnected device |

| Scenario | Action |
| --- | --- |
| `loginFail(code, msg)` / `onBindFail(code, msg)` | Preserve the original `code`, `msg`, and timestamp and correlate SDK logs. Do not assume Partner API error codes apply |
| `TOKEN_INVALID` | Request a new Token from the partner backend, log in again, and restore the device connection |
| `LACK_PERMISSION` | App has no Bluetooth permission |
| `BLE_OFF` | Enable Bluetooth, then check connection preconditions again |
| `NO_AVAILABLE_DEVICE` | Guide the user through binding rather than repeatedly calling connect |
| `DEVICE_FINISH` | Indicate that device use has ended; do not keep reconnecting that device |

Login success, Bluetooth connection success, data synchronization completion, and cloud upload completion are separate outcomes. Handle their respective callbacks separately.

<a id="_5-recommended-flow"></a>

## Usage Notes
1. Call `preInit()` in `Application.onCreate()`, then complete `initSDK()` with a valid license.
2. Obtain `DreisamLib.getConnectManage()` and register logging, connection, synchronization, and real-time listeners.
3. Check permissions, complete host authorization, then call `login()`.
4. Call `connectDevice()` if a device is available; otherwise scan and call `bindDevice()`. No duplicate connection call is needed after binding.
5. Start background heartbeat checks as needed. Consume glucose through synchronization / real-time callbacks, or read the latest local value using `getLatestGlucose()`.
6. Use `disconnect()` to pause the connection and `stopHeartbeat()` to stop background checks. Use `logout()` for account exit. `destroyConnect()` deletes local glucose data; use only when cleanup is required.

For continuous background collection, manage the SDK and listener lifecycle centrally in the application and forward data and connection state to screens. Decide whether to disconnect or stop heartbeat checks when a screen closes based on application requirements.
