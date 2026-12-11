package com.dreisamlib.demo.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.EditText
import android.widget.Toast
import com.dreisam.demo.R
import com.dreisamlib.demo.app.BaseActivity
import com.dreisamlib.demo.app.MyApp
import com.dreisamlib.demo.ctrl.ConnectCtrl
import com.dreisamlib.demo.constant.Constans
import com.dreisamlib.demo.dialog.CommDialog
import com.dreisamlib.demo.utils.AppLogUtils
import com.dreisamlib.demo.utils.CommonUtil
import com.dreisamlib.demo.utils.NotifyUtils
import com.dreisamlib.demo.utils.PermissionManager
import com.dreisamlib.demo.utils.PermissionManager.OnRequestPermissionCallback
import com.dreisamlib.demo.utils.PermissionManager.requestBluetoothScanConnectPermission
import com.dreisamlib.demo.utils.ToastUtil
import com.dreisamlib.lib.api.DreisamLib
import com.dreisamlib.lib.bean.DrisamDeviceModel
import com.dreisamlib.lib.listener.OnLoginListener


/**
 * 登录/注册界面
 */
class LRActivity : BaseActivity(), View.OnClickListener {
    private lateinit var editText: EditText
    private var accessToken: String? = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_lr)
        initView()
    }

    private fun initView() {
        findViewById<View>(R.id.LR_BT_L).setOnClickListener(this)

        editText = findViewById(R.id.LR_ET_USER_ID)
        accessToken = MyApp.sharedPreferUtils.getString(Constans.KEY_USER_TOKEN, "")
        editText.setText(accessToken.orEmpty())

    }


    override fun onResume() {
        super.onResume()
        AppLogUtils.debug("onResume")
        if (accessToken?.isNotEmpty() == true) {
            login()
        }
    }

    override fun onClick(v: View) {
        if (v.getId() == R.id.LR_BT_L) {
            accessToken = editText.text.toString().trim()
            login()
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode == RESULT_OK && requestCode == 200) {
            editText.setText(data?.getStringExtra("id"))
        }
    }


    fun login() {
        accessToken = accessToken?.trim()
        if (accessToken.isNullOrBlank()) {
            editText.error = getString(R.string.access_token_required)
            editText.requestFocus()
            Toast.makeText(this, R.string.access_token_required, Toast.LENGTH_LONG).show()
            return
        }
        // Stop before login/connection if the packaged authorization file is unavailable.
        if (!ConnectCtrl.initSDK()) {
            Toast.makeText(this, R.string.license_file_error, Toast.LENGTH_LONG).show()
            return
        }
        if (!CommonUtil.isBlueEnable()) {
            CommonUtil.showOpenBluetoothDialog(this)
            return
        }
        if (!CommonUtil.isLocationEnabled() && CommonUtil.isNeedCheckLocation()) {
            CommonUtil.showOpenLocationDialog(this)
            return
        }
        DreisamLib.getConnectManage().checkPreConditions { granted, missingPermissions ->
            if (granted) {
                PermissionManager.requestNotifyPermission(
                    this,
                    object : OnRequestPermissionCallback {
                        override fun onGranted(allGranted: Boolean) {
                            // Notification permission affects notification visibility, not SDK login or BLE access.
                            if (!allGranted) {
                                Toast.makeText(this@LRActivity, R.string.notifications_disabled, Toast.LENGTH_LONG).show()
                            }
                            showBatteryNeedsSettingDialog()
                        }
                    })
            } else {
                requestBluetoothScanConnectPermission(this, object : OnRequestPermissionCallback {
                    override fun onGranted(allGranted: Boolean) {
                        if (allGranted) {
                            login()
                        }
                    }
                })
            }
        }

    }

    /**
     *
     */
    private fun showBatteryNeedsSettingDialog() {
        if (PermissionManager.checkIgnoreBatteryOptimizationsPermission()) {
            goMain()
            return
        }
        val dialog = CommDialog(this)
        dialog.message =
            "The system may automatically close the application. To ensure that the application can obtain blood sugar data normally, please go to the phone Settings to turn off the battery optimization of the application or set it to unlimited."
        dialog.onSelectListener = object : CommDialog.OnSelectListener {
            override fun onConfirm() {
                super.onConfirm()
                PermissionManager.requestIgnoreBatteryOptimizationsPermission(
                    this@LRActivity,
                    object : OnRequestPermissionCallback {
                        override fun onGranted(allGranted: Boolean) {
                            goMain()
                        }
                    })
            }
        }
        dialog.show()
    }


    fun goMain() {
        // region 为平台约定的数据区域编码，须与 accessToken 所属用户的数据区域一致。
        // 此处 test 为 Demo 示例配置，实际值请在对接时向平台确认。
        // region is the platform-assigned data region and must match the user associated with accessToken.
        // test is the Demo example configuration; confirm the actual region with the platform during onboarding.
        val region = "test"
        showLoading()
        // 一个 accessToken 同时只能绑定、连接一台设备。
        // Demo 未实现单点登录控制或多端互斥；每位开发者应使用各自的 token，勿共用。
        // One accessToken can be bound to and connected to only one device at a time.
        // The Demo does not enforce a single login session or prevent concurrent sessions.
        // Each developer must use a separate token; do not share one across developers or Demo instances.
        DreisamLib.getConnectManage().login(region, accessToken, object : OnLoginListener {


            override fun loginSucc(hasAvailableDevice: Boolean, deviceInfo: DrisamDeviceModel) {
                hideLoading()
                MyApp.sharedPreferUtils.putString(Constans.KEY_USER_TOKEN, accessToken)
                AppLogUtils.debug("LOGIN_OK hasAvailableDevice=$hasAvailableDevice")
                NotifyUtils.createNotificationChannel()
                NotifyUtils.sendGlucoseService()
                //如果没有可用设备则需要去绑定。
                if (hasAvailableDevice) {
                    MyApp.sharedPreferUtils.putString(Constans.KEY_DEV_NAME, deviceInfo.deviceSn)
                    startActivity(Intent(this@LRActivity, MainActivity::class.java))
                    finish()
                } else {
                    startActivity(Intent(this@LRActivity, BindActivity::class.java))
                    finish()
                }
            }

            override fun loginFail(code: Int, msg: String?) {
                hideLoading()
                AppLogUtils.debug("loginFail: $code  $msg")
                MyApp.sharedPreferUtils.putString(Constans.KEY_USER_TOKEN, "")
                ToastUtil.showToast(msg)
            }

        })

    }
}
