# 德莱森 CGM SDK Android API 参考

<a id="一、概述"></a>

## 概述
德莱森 CGM SDK 提供用户登录、设备绑定、蓝牙连接、血糖数据同步及日志回调等能力，支持管理当前用户的一台设备。本文说明公开 API 的调用方式与接入流程。

<a id="二、初始化"></a>

## 初始化
<a id="_2-1-预初始化"></a>

### 预初始化
必须在 `Application.onCreate()` 主线程中调用，不采集设备信息。

**调用方式**

```java
public static void preInit(Application context)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `context` | `Application` | 是 | App 的 Application 实例 |

<a id="_2-2-正式初始化"></a>

### 初始化 SDK
必须先调用 `preInit()`，再调用 `initSDK()`，之后才能使用连接管理接口。

**调用方式**

```java
public static void initSDK(String license, DreisamLibBuilder builder)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `license` | `String` | 是 | 开发者平台签发的 SDK 授权字符串，须与应用包名匹配；与服务端 app_id、用户 Token 不同 |
| `builder` | `DreisamLibBuilder` | 是 | 初始化配置 |

将 Dreisam 签发、与应用 `applicationId` 匹配的完整授权原文保存到 `app/src/main/assets/license.pem`，替换 `REPLACE_WITH_YOUR_SDK_LICENSE` 占位内容。文件使用 UTF-8，无需再次编码或添加 BEGIN/END 标记。`AssetLicense` 是 Demo 的 Kotlin 文件读取工具，不属于 SDK API；Java 示例需导入 `com.dreisamlib.demo.utils.AssetLicense` 并调用 `AssetLicense.INSTANCE.read(this)`，Kotlin 中使用 `AssetLicense.read(this)`。SDK 初始化仍接收读取后的字符串。

```java
DreisamLib.preInit(this); // 在 Application.onCreate() 中调用
DreisamLibBuilder builder = new DreisamLibBuilder();
builder.setHideLog(false);
String license = AssetLicense.INSTANCE.read(this);
DreisamLib.initSDK(license, builder);
```

<a id="_2-3-初始化配置类-dreisamlibbuilder"></a>

### 初始化配置类（DreisamLibBuilder）
| 方法 | 说明 |
| --- | --- |
| `setHideLog(boolean hideLog)` | 是否隐藏日志，默认 `true`；调试时可设为 `false` |
| `isHideLog()` | 获取日志隐藏状态 |

<a id="_2-4-获取公开接口与版本"></a>

### 获取连接管理接口
初始化成功后获取连接管理接口。后续登录、设备操作和回调注册均通过 `manager` 调用。

**调用方式**

```java
public static IDreisamConnectManager getConnectManage()
```

```java
IDreisamConnectManager manager = DreisamLib.getConnectManage();
```

<a id="sdk-version"></a>

### 获取 SDK 版本
**调用方式**

```java
public static String getVersionName()
```

**返回值**：带 `DreisamLib_Android_V` 前缀的 SDK 版本字符串。

<a id="_3-1-连接前置条件检查"></a>

### 连接前置条件检查
检查当前蓝牙相关权限并通过回调返回结果。应用需自行申请缺失权限，授权后重新检查。登录、绑定的鉴权结果分别通过对应接口回调返回。

**调用方式**

```java
void checkPreConditions(OnPreCheckListener listener)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `listener` | `OnPreCheckListener` | 是 | 权限检查结果监听器 |

**回调说明**

| 回调 | 说明 |
| --- | --- |
| `onSystemPermissionChanged(boolean granted, List<String> missingPermissions)` | `granted` 表示权限是否齐全；`missingPermissions` 为缺失权限列表 |

<span id="四、使用流程示例"></span>
<span id="读取授权文件"></span>
<span id="application-初始化"></span>
<span id="activity-接入"></span>

<a id="三、核心功能接口"></a>

## 用户登录
<a id="_3-2-登录"></a>

### 登录
关联用户平台 Token 和区域信息，获取当前用户可用设备。

`accessToken` 使用 Partner API 返回的 `access_token`，获取方式详见 [Partner API 参考](https://gitcode.com/dreisamtech/dreisam-docs/blob/main/apps/sdkpro/src/cn/api/interface-documentation.md)。

**一个 `accessToken` 同时只能绑定、连接一台设备。Demo 未实现单点登录控制或多端互斥；每位开发者应使用独立 token，勿让多个开发者或多个 Demo 实例同时共用同一 token。**

**调用方式**

```java
void login(String region, String accessToken, OnLoginListener listener)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `region` | `String` | 是 | Dreisam 为当前应用提供的区域编码 |
| `accessToken` | `String` | 是 | Partner API 返回的 `data.access_token`，由合作方服务端下发给 App |
| `listener` | `OnLoginListener` | 是 | 登录结果监听器 |

**回调说明**

| 回调 | 说明 |
| --- | --- |
| `loginSucc(boolean hasAvailableDevice, DrisamDeviceModel deviceInfoModel)` | 登录成功；有可用设备时调用 `connectDevice()`，否则引导用户绑定 |
| `loginFail(int code, String msg)` | 登录失败，返回错误码与说明 |

普通网络失败时，SDK 可使用尚未过期的本地设备缓存回调登录成功；登录成功不表示蓝牙已连接。

<a id="_3-3-登出"></a>

### 退出登录
退出 SDK 登录状态、释放设备连接并清理 SDK 本地用户缓存和血糖数据，不代表服务端解绑或结束设备使用。需要切换账号时使用；仅离开页面不应直接退出登录。若不再需要后台心跳，应同时调用 `stopHeartbeat()`。

**调用方式**

```java
void logout()
```

<a id="设备绑定"></a>

## 设备绑定
<a id="_3-4-设备绑定"></a>

### 绑定设备
登录成功后，传入设备二维码对应的完整设备序列号。SDK 完成设备连接与设备绑定，无需应用另外发起服务端绑定请求。

**调用方式**

```java
void bindDevice(String deviceSn, OnBindListener listener)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `deviceSn` | `String` | 是 | 设备二维码对应的完整设备序列号 |
| `listener` | `OnBindListener` | 是 | 绑定状态监听器 |

**回调说明**

| 回调 | 说明 |
| --- | --- |
| `onBindFail(int code, String msg)` | 绑定失败 |
| `onBindSuccess(DrisamDeviceModel deviceInfoModel)` | 设备绑定成功；此时无需再次调用 `connectDevice()` |
| `onBinding(DreisamBindingEnum bindingCode)` | 绑定过程状态 |

取值见 [DreisamBindingEnum](#dreisambindingenum)。

请在发起绑定前注册连接状态、历史血糖和实时血糖回调，并以 `onBindSuccess()` 作为绑定成功的判断依据。

开始新绑定会断开原设备连接，保留已同步数据和已注册的监听器。绑定请求提交后，请等待结果再发起新的绑定；重复请求将回调失败。

<a id="取消进行中的绑定"></a>

### 取消绑定流程
此操作不是服务端解绑，也不结束设备使用。

**调用方式**

```java
boolean cancleBindDevice()
```

- 返回 `true`：已取消尚未提交的绑定并释放连接，或当前没有绑定任务。
- 返回 `false`：已经进入 `BINDTING`／正式请求提交阶段，原绑定继续等待结果，App 应保留结果处理。

<a id="_3-5-设备连接管理"></a>

## 设备连接
<a id="_3-5-1-连接设备"></a>

### 连接设备
登录成功且有可用设备时，连接当前用户设备，无需传入设备序列号。无可用设备时应先绑定；绑定过程中无需重复调用连接。

**调用方式**

```java
void connectDevice()
```

设备意外断开后，SDK 会自动尝试重连。请保持蓝牙开启、授予所需权限，并按需启动心跳检测；后台恢复时间受 Android 系统调度影响。

<a id="_3-5-2-检查设备连接状态"></a>

### 检查设备连接状态
返回 `true` 表示蓝牙已连接，`false` 表示未连接。血糖数据通过同步和实时回调获取。

**调用方式**

```java
boolean isDeviceConnected()
```

<a id="_3-5-3-主动断开"></a>

### 主动断开
主动断开当前设备并暂停自动重连，保留本地血糖数据。需要恢复时再次主动调用 `connectDevice()`。绑定期间会尝试取消绑定，其取消边界与 `cancleBindDevice()` 相同。

**调用方式**

```java
void disconnect()
```

<a id="_3-5-4-结束设备使用"></a>

### 永久结束设备使用
向服务端请求结束当前设备使用周期，成功后设备不可再继续使用；SDK 清理连接、设备缓存及本地血糖数据。结果由 `succ(Boolean)` 或 `fail(int, String)` 返回，不应将其用作普通断开。

**调用方式**

```java
void finishDevice(ValueCallBack<Boolean> valueCallBack)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `valueCallBack` | `ValueCallBack<Boolean>` | 是 | 结束设备结果回调；成功或失败以回调为准 |

<a id="_3-5-5-连接状态监听"></a>

### 连接状态回调
取值见 [DreisamConnectEnum](#dreisamconnectenum)。

**调用方式**

```java
void connectListener(OnConnectListener onConnectListener)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `onConnectListener` | `OnConnectListener` | 是 | 连接过程与异常状态监听器 |

**回调说明**

| 回调 | 说明 |
| --- | --- |
| `onConnectFail(DreisamConnectEnum state)` | 连接失败或异常原因 |
| `onConnectState(DreisamConnectEnum state)` | 连接过程及业务状态变化 |
| `onConnectSuccess()` | 连接成功提示；血糖数据就绪后通过数据回调返回 |

`onConnectSuccess()` 用于连接状态提示，不作为蓝牙实时状态或血糖数据就绪的唯一判断依据。需要查询蓝牙当前状态时调用 `isDeviceConnected()`；获取血糖数据请处理同步和实时数据回调。

<a id="_3-5-6-销毁连接及本地数据"></a>

### 销毁连接及本地数据
停止设备连接并清理设备缓存及 SDK 本地血糖数据。仅在确需清理数据时调用；临时断开使用 `disconnect()`，账号退出使用 `logout()`。结束设备使用调用 `finishDevice()`。如需停止后台心跳，另行调用 `stopHeartbeat()`。

**调用方式**

```java
void destroyConnect()
```

<a id="_3-6-心跳检测"></a>

### 心跳检测
**调用方式**

```java
void startHeartbeat()
void stopHeartbeat()
```

`startHeartbeat()` 启动周期性连接检查，调度间隔约 5 分钟，用于设备连接和数据接收异常后的自动恢复。实际触发时间受 Android 后台限制影响；主动断开的设备不参与自动重连。

`stopHeartbeat()` 停止该后台调度，不会主动断开设备、清理数据或退出登录。该接口用于连接维护，不决定实时血糖数据的回调周期。

<a id="_3-7-数据交互"></a>

## 数据回调
<a id="_3-7-1-历史同步监听"></a>

### 历史血糖回调
预热数据的输出受 license 控制，预热期间可能不触发同步回调。同步完成时数据列表可能为空，请以实际返回的数据更新界面。

**调用方式**

```java
void setSyncDatasListener(OnSyncDatasCallBack callBack)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `callBack` | `OnSyncDatasCallBack` | 是 | 历史数据同步监听器 |

**回调说明**

| 回调 | 说明 |
| --- | --- |
| `onSyncStart(int totalCount)` | 本轮历史同步开始，参数为待同步数量 |
| `onSyncProgress(int progress)` | 同步进度，`0–100` |
| `onSyncComplete(boolean success, List<DreisamGlucoseModel> datas)` | 本轮同步完成，返回本次同步的血糖数据；列表可能为空 |

`success` 表示本轮数据同步结果，不表示云端上传结果。应用应处理返回的数据；收到 `TOKEN_INVALID` 时重新登录。

SDK 按 license 配置的有效使用周期筛选新接收的血糖记录，超出有效截止时间的新增记录不进入正常数据回调。历史同步仍可能返回有效期内的记录，请按数据时间展示。

通过此监听接收历史血糖数据，应用可按业务需要保存已接收的数据。

<a id="_3-7-2-实时数据回调"></a>

### 实时血糖回调
正常情况下，实时血糖数据约 3 分钟返回一条。实际回调时间受设备连接、数据同步及 license 授权范围影响。

**调用方式**

```java
void realTimeDataCallBack(OnAnalzeDatatListener listener)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `listener` | `OnAnalzeDatatListener` | 是 | 实时血糖数据监听器 |

**回调说明**

| 回调 | 说明 |
| --- | --- |
| `analzeData(DreisamGlucoseModel data)` | 实时血糖数据 |

<a id="_3-7-4-获取最新本地血糖"></a>

### 获取最新本地血糖数据
获取当前设备已保存且允许读取的最新血糖，不发起新的蓝牙读取、历史同步或网络请求。返回值同样受 license 输出权限控制。

**调用方式**

```java
void getLatestGlucose(ValueCallBack<DreisamGlucoseModel> callBack)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `callBack` | `ValueCallBack<DreisamGlucoseModel>` | 是 | 最新本地血糖结果回调 |

**回调说明**

| 回调 | 说明 |
| --- | --- |
| `succ(DreisamGlucoseModel data)` | 返回最新本地血糖 |
| `fail(-1000, String msg)` | SDK 尚未初始化，请先完成初始化 |
| `fail(-1101, String msg)` | 首批数据加载中，请等待同步或实时数据回调后刷新 |
| `fail(-1102, String msg)` | 暂无可返回的数据 |

<a id="_3-9-设置血糖高低阈值"></a>

### 设置血糖目标范围
请在登录并发起设备连接后设置。参数须满足 `targetLow >= 0`、`targetHigh > targetLow`；成功返回 `true`，未登录、参数不满足要求或尚未建立设备连接上下文时返回 `false`。

**调用方式**

```java
boolean setTargetValue(float targetHigh, float targetLow)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `targetHigh` | `float` | 是 | 高血糖阈值，mmol/L |
| `targetLow` | `float` | 是 | 低血糖阈值，mmol/L |

<a id="_3-8-日志监听"></a>

## 日志回调
### 注册日志回调

建议初始化后、登录和连接前注册，并在 App 中记录日志接收时间，便于关联初始化、扫描、连接、同步和上传过程。

**调用方式**

```java
void setConnectLog(OnConnectLogListener onConnectLogListener)
```

**参数说明**

| 参数 | 类型 | 必填 | 说明 |
| --- | --- | --- | --- |
| `onConnectLogListener` | `OnConnectLogListener` | 是 | SDK 日志监听器 |

**回调说明**

| 回调 | 说明 |
| --- | --- |
| `onConnectLog(int state, String msg)` | SDK 连接及业务日志；`state` 为日志状态码，`msg` 为日志内容 |

<a id="数据模型"></a>

## 数据模型
设备信息和血糖数据通过以下模型返回。血糖时间使用 Unix 秒，设备激活、绑定和结束时间使用 Unix 毫秒；请按字段单位处理。

<a id="设备信息模型-drisamdevicemodel"></a>

### DrisamDeviceModel（设备信息）
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `deviceSn` | `String` | 完整设备序列号 |
| `activatedAt` | `long` | 激活时间戳，Unix 毫秒 |
| `boundAt` | `long` | 绑定时间戳，Unix 毫秒 |
| `estimatedEndAt` | `long` | 预计结束时间戳，Unix 毫秒 |
| `partnerId` | `String` | 合作方/渠道商ID |
| `status` | `int` | 设备状态：0 未绑定、1 已绑定、2 已激活、3 已结束 |

设备时间字段为 Unix 毫秒时间戳，值为 `0` 时表示暂无时间信息。请通过 `hasAvailableDevice` 判断是否有可用设备。

<a id="_3-7-3-血糖模型-dreisamglucosemodel"></a>

### DreisamGlucoseModel（血糖数据）
| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `createTime` | `Long` | 血糖时间戳，Unix 秒 |
| `saveTime` | `Long` | 保存时间戳，Unix 秒 |
| `sequenceNumber` | `Int` | SDK 数据记录连续序号 |
| `glucose` | `Float` | 血糖值，mmol/L |
| `targetLevel` | `Int` | 0 正常、-5 偏低、5 偏高 |
| `trend` | `Int` | 1 平稳、5 缓慢上升、10 缓慢下降、15 快速上升、20 快速下降 |

Java 中通过 `getCreateTime()`、`getSequenceNumber()`、`getGlucose()` 等 getter 访问属性。`sequenceNumber` 表示 SDK 数据记录的连续序号。

`printMessage()` 返回格式化血糖信息字符串。时间显示可将 `getCreateTime()` 乘以 `1000L` 转为毫秒后自行格式化。

<a id="错误处理"></a>

## 状态与错误码
### DreisamBindingEnum

| 枚举值 | 说明 |
| --- | --- |
| `CHEACKING` | 校验中 |
| `SCANTING` | 扫描中 |
| `CONNECTING` | 蓝牙连接中 |
| `INTERACTING` | 已连接，设备信息交互中 |
| `BINDTING` | 设备绑定中 |

### DreisamConnectEnum

| 枚举值 | 说明 |
| --- | --- |
| `AUTHENTICATION_FAIL` | 设备认证失败 |
| `LACK_PERMISSION` | App 蓝牙无权限 |
| `DEVICE_CONNECTING` | 设备连接或恢复连接中 |
| `SHOW_CONNECTING` | 需要向用户显示连接中，通常与最新数据已过期且尚未连接有关 |
| `BLE_OFF` | 蓝牙关闭 |
| `NO_AVAILABLE_DEVICE` | 无可用设备 |
| `TOKEN_INVALID` | Token 无效，需要处理重新登录 |
| `DEVICE_FINISH` | 设备已结束使用 |
| `DEVICE_DISCONNECT` | 设备未连接／断开相关失败状态 |

| 场景 | 处理建议 |
| --- | --- |
| `loginFail(code, msg)` / `onBindFail(code, msg)` | 保存原始 `code`、`msg` 和发生时间，结合 SDK 日志排查；不要直接套用 Partner API 错误码表 |
| `TOKEN_INVALID` | 向合作方服务端请求新 Token，重新登录后恢复设备连接 |
| `LACK_PERMISSION` | App 蓝牙无权限 |
| `BLE_OFF` | 开启蓝牙后，再检查连接前置条件 |
| `NO_AVAILABLE_DEVICE` | 引导用户扫码绑定，不循环调用连接接口 |
| `DEVICE_FINISH` | 提示设备使用已结束，不继续重连该设备 |

登录成功、蓝牙连接成功、数据同步完成和云端上传完成是不同结果；请分别处理对应回调。

<a id="五、使用流程建议"></a>

## 调用注意事项
1. 在 `Application.onCreate()` 中调用 `preInit()`，再用有效 license 完成 `initSDK()`。
2. 获取 `DreisamLib.getConnectManage()`，注册日志、连接状态、历史血糖和实时血糖回调。
3. 检查权限，由 App 完成授权，然后调用 `login()`。
4. 有可用设备时调用 `connectDevice()`；否则扫码后调用 `bindDevice()`，成功后无需重复连接。
5. 按需启动后台心跳，从同步／实时回调消费血糖，也可通过 `getLatestGlucose()` 读取最新本地值。
6. 临时停止设备连接使用 `disconnect()`；停止后台检查使用 `stopHeartbeat()`。账号退出使用 `logout()`；`destroyConnect()` 会删除本地血糖数据，仅在确需清理时使用。

如需持续后台采集，建议由应用统一管理 SDK 和监听器生命周期，并将数据和连接状态分发到页面。页面退出时，按业务需求决定是否断开连接或停止心跳。
