package com.dreisamlib.demo.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import androidx.activity.OnBackPressedCallback
import com.dreisam.demo.R
import com.dreisamlib.demo.app.BaseActivity
import com.dreisamlib.demo.app.MyApp
import com.dreisamlib.demo.constant.Constans
import com.dreisamlib.demo.ctrl.ConnectCtrl
import com.dreisamlib.demo.utils.AppLogUtils
import com.dreisamlib.demo.utils.ToastUtil
import com.dreisamlib.lib.api.DreisamLib
import com.dreisamlib.lib.bean.DrisamDeviceModel
import com.dreisamlib.lib.bean.DreisamBindingEnum
import com.dreisamlib.lib.listener.OnBindListener

/** Demonstrates one server binding attempt and the SDK's cancellation boundary. */
class BindActivity : BaseActivity(), View.OnClickListener {
    private lateinit var scanBt: Button
    private var bindingInProgress = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_bind)
        scanBt = findViewById(R.id.scanBt)
        scanBt.setOnClickListener(this)
        findViewById<View>(R.id.logout).setOnClickListener(this)
        // Keep the page open when cancellation is rejected for an already-submitted request.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (cancelBinding()) finish()
            }
        })
    }

    override fun onClick(v: View) {
        when (v.id) {
            R.id.scanBt -> if (!bindingInProgress) {
                startActivityForResult(Intent(this, ScanActivity::class.java), 200)
            }
            R.id.logout -> {
                // A submitted binding must finish before account teardown.
                if (!cancelBinding()) return
                ConnectCtrl.logout()
                startActivity(Intent(this, LRActivity::class.java))
                finish()
            }
        }
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (resultCode != RESULT_OK || requestCode != 200 || bindingInProgress) return
        val deviceSn = data?.getStringExtra("sn")?.trim().orEmpty()
        if (deviceSn.isEmpty()) {
            ToastUtil.showToast("Please scan a valid device QR code")
            return
        }
        bindingInProgress = true
        scanBt.isEnabled = false
        // Keep progress on the button so Back remains available for SDK-aware cancellation.
        scanBt.text = "Checking"
        AppLogUtils.debug("BIND_START device=$deviceSn")
        DreisamLib.getConnectManage().bindDevice(deviceSn, object : OnBindListener {
            override fun onBindFail(code: Int, msg: String?) {
                bindingInProgress = false
                AppLogUtils.debug("BIND_FAIL code=$code message=$msg")
                if (isFinishing || isDestroyed) return
                resetBindingUi()
                ToastUtil.showToast(msg)
            }

            override fun onBindSuccess(deviceInfo: DrisamDeviceModel) {
                bindingInProgress = false
                AppLogUtils.debug("BIND_OK device=${deviceInfo.deviceSn}")
                if (isFinishing || isDestroyed) return
                resetBindingUi()
                MyApp.sharedPreferUtils.putString(Constans.KEY_DEV_NAME, deviceInfo.deviceSn)
                // Binding already established the connection; MainActivity reuses it.
                startActivity(Intent(this@BindActivity, MainActivity::class.java))
                finish()
            }

            override fun onBinding(state: DreisamBindingEnum) {
                AppLogUtils.debug("BIND_STATE state=$state")
                if (isFinishing || isDestroyed) return
                scanBt.text = when (state) {
                    DreisamBindingEnum.CHEACKING -> "Checking"
                    DreisamBindingEnum.SCANTING -> "Scanning"
                    DreisamBindingEnum.CONNECTING -> "Connecting"
                    DreisamBindingEnum.INTERACTING -> "Reading device information"
                    DreisamBindingEnum.BINDTING -> "Binding"
                }
            }
        })
    }

    /** False means the server request was submitted; stay on this screen to receive its result. */
    private fun cancelBinding(): Boolean {
        if (!bindingInProgress) return true
        val canceled = DreisamLib.getConnectManage().cancleBindDevice()
        AppLogUtils.debug("BIND_CANCEL accepted=$canceled")
        if (!canceled) {
            ToastUtil.showToast("Binding is being completed. Please wait for the result.")
            return false
        }
        bindingInProgress = false
        resetBindingUi()
        return true
    }

    private fun resetBindingUi() {
        scanBt.isEnabled = true
        scanBt.text = "Go to Bind"
    }

    override fun onDestroy() {
        // Release an unsubmitted attempt if Android destroys the screen; submitted requests continue.
        if (bindingInProgress) DreisamLib.getConnectManage().cancleBindDevice()
        super.onDestroy()
    }
}
