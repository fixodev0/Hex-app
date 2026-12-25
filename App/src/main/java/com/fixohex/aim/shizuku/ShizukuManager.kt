package com.fixohex.aim.shizuku

import android.content.pm.PackageManager
import android.os.IBinder
import rikka.shizuku.Shizuku

object ShizukuManager {

    const val REQUEST_CODE = 1001

    private var binderAlive = false
    private var permissionGranted = false
    private var uid: Int = -1

    private val binderListener = Shizuku.OnBinderReceivedListener { _: IBinder? ->
        binderAlive = true
        refreshPermission()
    }

    private val binderDeadListener = Shizuku.OnBinderDeadListener {
        binderAlive = false
        permissionGranted = false
        uid = -1
    }

    private val permissionListener =
        Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
            if (requestCode == REQUEST_CODE) {
                permissionGranted = grantResult == PackageManager.PERMISSION_GRANTED
            }
        }

    fun init() {
        Shizuku.addBinderReceivedListenerSticky(binderListener)
        Shizuku.addBinderDeadListener(binderDeadListener)
        Shizuku.addRequestPermissionResultListener(permissionListener)
    }

    fun isBinderAlive(): Boolean {
        binderAlive = Shizuku.pingBinder()
        return binderAlive
    }

    fun refreshPermission() {
        if (!isBinderAlive()) { permissionGranted = false; return }
        permissionGranted = Shizuku.checkSelfPermission() == PackageManager.PERMISSION_GRANTED
    }

    fun isPermissionGranted(): Boolean {
        refreshPermission()
        return permissionGranted
    }

    fun requestPermission() {
        if (isBinderAlive() && !isPermissionGranted()) {
            Shizuku.requestPermission(REQUEST_CODE)
        }
    }

    fun getUid(): Int {
        if (isBinderAlive()) uid = Shizuku.getUid()
        return uid
    }

    fun isReady(): Boolean = isBinderAlive() && isPermissionGranted()
}