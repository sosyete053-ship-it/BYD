package com.example.data.hardware

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import android.provider.ContactsContract
import android.telephony.PhoneStateListener
import android.telephony.TelephonyCallback
import android.telephony.TelephonyManager
import androidx.core.content.ContextCompat
import com.example.data.model.AudioOutputRoute
import com.example.data.model.BtDeviceItem
import com.example.data.model.CallStatusLabel
import com.example.data.model.ContactItem
import com.example.data.model.PermissionSnapshot
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class PhoneBtManager(private val context: Context) {
    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    private val telephonyManager = context.getSystemService(Context.TELEPHONY_SERVICE) as TelephonyManager
    private val btManager = context.getSystemService(Context.BLUETOOTH_SERVICE) as? BluetoothManager
    private val btAdapter: BluetoothAdapter? = btManager?.adapter

    private val _isOnline = MutableStateFlow(checkCurrentlyOnline())
    val isOnline: StateFlow<Boolean> = _isOnline.asStateFlow()

    private val _callStatus = MutableStateFlow(CallStatusLabel.UNKNOWN)
    val callStatus: StateFlow<CallStatusLabel> = _callStatus.asStateFlow()

    private val _pairedDevices = MutableStateFlow<List<BtDeviceItem>>(emptyList())
    val pairedDevices: StateFlow<List<BtDeviceItem>> = _pairedDevices.asStateFlow()

    private val _audioRoute = MutableStateFlow(AudioOutputRoute.AUTO)
    val audioRoute: StateFlow<AudioOutputRoute> = _audioRoute.asStateFlow()

    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var telephonyCallback: Any? = null

    fun snapshotPermissions(): PermissionSnapshot {
        fun granted(perm: String) = ContextCompat.checkSelfPermission(context, perm) == PackageManager.PERMISSION_GRANTED
        val btOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            granted(Manifest.permission.BLUETOOTH_CONNECT)
        } else true
        val notifOk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            granted(Manifest.permission.POST_NOTIFICATIONS)
        } else true
        return PermissionSnapshot(
            fineLocation = granted(Manifest.permission.ACCESS_FINE_LOCATION),
            coarseLocation = granted(Manifest.permission.ACCESS_COARSE_LOCATION),
            bluetoothConnect = btOk,
            recordAudio = granted(Manifest.permission.RECORD_AUDIO),
            readContacts = granted(Manifest.permission.READ_CONTACTS),
            readPhoneState = granted(Manifest.permission.READ_PHONE_STATE),
            postNotifications = notifOk
        )
    }

    fun startObservers() {
        registerNetworkCallback()
        refreshPairedBluetoothDevices()
        registerCallStateObserver()
    }

    fun stopObservers() {
        networkCallback?.let { cb ->
            runCatching { connectivityManager.unregisterNetworkCallback(cb) }
        }
        networkCallback = null
        unregisterCallStateObserver()
    }

    private fun checkCurrentlyOnline(): Boolean {
        val network = connectivityManager.activeNetwork ?: return false
        val caps = connectivityManager.getNetworkCapabilities(network) ?: return false
        return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
    }

    private fun registerNetworkCallback() {
        if (networkCallback != null) return
        val cb = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                _isOnline.value = checkCurrentlyOnline()
            }

            override fun onLost(network: Network) {
                _isOnline.value = checkCurrentlyOnline()
            }

            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                _isOnline.value = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            }
        }
        networkCallback = cb
        val req = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        runCatching { connectivityManager.registerNetworkCallback(req, cb) }
    }

    fun isBluetoothEnabled(): Boolean = runCatching { btAdapter?.isEnabled == true }.getOrDefault(false)

    @SuppressLint("MissingPermission")
    fun refreshPairedBluetoothDevices() {
        val perms = snapshotPermissions()
        val adapter = btAdapter
        if (!perms.bluetoothConnect || adapter == null) {
            _pairedDevices.value = emptyList()
            return
        }
        val activeBtConnected = isBluetoothAudioOutputActive()
        val bonded = runCatching { adapter.bondedDevices.orEmpty() }.getOrDefault(emptySet())
        val list = bonded.map { device ->
            val name = runCatching { device.name }.getOrNull().orEmpty().ifBlank { "Bluetooth Cihazı" }
            val isVehicle = listOf("byd", "seal", "car", "auto", "sync", "multimedia", "handsfree")
                .any { name.lowercase().contains(it) }
            val isConn = isDeviceConnectedReflection(device) || (activeBtConnected && isVehicle)
            BtDeviceItem(
                name = name,
                address = device.address ?: "",
                isConnected = isConn,
                isVehicleCandidate = isVehicle
            )
        }.sortedWith(compareByDescending<BtDeviceItem> { it.isConnected }.thenByDescending { it.isVehicleCandidate }.thenBy { it.name })
        _pairedDevices.value = list
    }

    private fun isDeviceConnectedReflection(device: BluetoothDevice): Boolean = runCatching {
        val m = device.javaClass.getMethod("isConnected")
        m.invoke(device) as? Boolean ?: false
    }.getOrDefault(false)

    fun isBluetoothAudioOutputActive(): Boolean {
        val outputs = audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS)
        return outputs.any {
            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_A2DP ||
                it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO ||
                (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && it.type == AudioDeviceInfo.TYPE_BLE_HEADSET)
        }
    }

    fun setAudioOutputRoute(route: AudioOutputRoute) {
        _audioRoute.value = route
        runCatching {
            when (route) {
                AudioOutputRoute.BLUETOOTH -> {
                    audioManager.mode = AudioManager.MODE_IN_COMMUNICATION
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val btDev = audioManager.availableCommunicationDevices.firstOrNull {
                            it.type == AudioDeviceInfo.TYPE_BLUETOOTH_SCO || it.type == AudioDeviceInfo.TYPE_BLE_HEADSET
                        }
                        if (btDev != null) audioManager.setCommunicationDevice(btDev)
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.startBluetoothSco()
                        @Suppress("DEPRECATION")
                        audioManager.isBluetoothScoOn = true
                    }
                }
                AudioOutputRoute.SPEAKER -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val spk = audioManager.availableCommunicationDevices.firstOrNull {
                            it.type == AudioDeviceInfo.TYPE_BUILTIN_SPEAKER
                        }
                        if (spk != null) audioManager.setCommunicationDevice(spk)
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.isBluetoothScoOn = false
                        @Suppress("DEPRECATION")
                        audioManager.isSpeakerphoneOn = true
                    }
                    audioManager.mode = AudioManager.MODE_NORMAL
                }
                AudioOutputRoute.AUTO -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        audioManager.clearCommunicationDevice()
                    } else {
                        @Suppress("DEPRECATION")
                        audioManager.stopBluetoothSco()
                        @Suppress("DEPRECATION")
                        audioManager.isBluetoothScoOn = false
                    }
                    audioManager.mode = AudioManager.MODE_NORMAL
                }
            }
        }
    }

    fun setMediaVolumePercent(percent: Int) {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val target = ((percent.coerceIn(0, 100) / 100.0) * max).toInt().coerceIn(0, max)
        runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, target, 0)
        }
    }

    fun getMediaVolumePercent(): Int {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val cur = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        return ((cur * 100.0) / max).toInt().coerceIn(0, 100)
    }

    @SuppressLint("MissingPermission")
    private fun registerCallStateObserver() {
        if (!snapshotPermissions().readPhoneState) {
            _callStatus.value = CallStatusLabel.UNKNOWN
            return
        }
        if (telephonyCallback != null) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val cb = object : TelephonyCallback(), TelephonyCallback.CallStateListener {
                override fun onCallStateChanged(state: Int) {
                    _callStatus.value = mapCallState(state)
                }
            }
            telephonyCallback = cb
            runCatching {
                telephonyManager.registerTelephonyCallback(context.mainExecutor, cb)
            }
        } else {
            @Suppress("DEPRECATION")
            val listener = object : PhoneStateListener() {
                @Deprecated("Deprecated in Java")
                override fun onCallStateChanged(state: Int, phoneNumber: String?) {
                    _callStatus.value = mapCallState(state)
                }
            }
            telephonyCallback = listener
            @Suppress("DEPRECATION")
            runCatching { telephonyManager.listen(listener, PhoneStateListener.LISTEN_CALL_STATE) }
        }
    }

    private fun unregisterCallStateObserver() {
        val cb = telephonyCallback ?: return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && cb is TelephonyCallback) {
            runCatching { telephonyManager.unregisterTelephonyCallback(cb) }
        } else if (cb is PhoneStateListener) {
            @Suppress("DEPRECATION")
            runCatching { telephonyManager.listen(cb, PhoneStateListener.LISTEN_NONE) }
        }
        telephonyCallback = null
    }

    private fun mapCallState(state: Int): CallStatusLabel = when (state) {
        TelephonyManager.CALL_STATE_RINGING -> CallStatusLabel.RINGING
        TelephonyManager.CALL_STATE_OFFHOOK -> CallStatusLabel.OFFHOOK
        else -> CallStatusLabel.IDLE
    }

    suspend fun searchContacts(query: String): List<ContactItem> = withContext(Dispatchers.IO) {
        if (!snapshotPermissions().readContacts) return@withContext emptyList()
        val results = mutableListOf<ContactItem>()
        val trimmed = query.trim()
        val selection = if (trimmed.isNotEmpty()) {
            "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} LIKE ?"
        } else null
        val args = if (trimmed.isNotEmpty()) arrayOf("%$trimmed%") else null

        runCatching {
            context.contentResolver.query(
                ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                arrayOf(
                    ContactsContract.CommonDataKinds.Phone._ID,
                    ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
                    ContactsContract.CommonDataKinds.Phone.NUMBER
                ),
                selection,
                args,
                "${ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME} ASC"
            )?.use { cursor ->
                val idIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone._ID)
                val nameIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
                val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
                var count = 0
                while (cursor.moveToNext() && count < 20) {
                    val id = if (idIdx >= 0) cursor.getString(idIdx) else "$count"
                    val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                    val num = if (numIdx >= 0) cursor.getString(numIdx).orEmpty() else ""
                    if (name.isNotBlank() && num.isNotBlank()) {
                        results += ContactItem(id, name, num)
                        count++
                    }
                }
            }
        }
        results
    }

    // Zero-permission compliant dialer handoff (never interferes with emergency calls)
    fun launchDialer(phoneNumber: String): String {
        val cleaned = phoneNumber.trim()
        if (cleaned.isEmpty()) return "Geçerli bir telefon numarası bulunamadı."
        val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$cleaned")).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            "Arama ekranı açılıyor: $cleaned"
        } catch (e: Exception) {
            "Arama başlatılamadı: ${e.localizedMessage ?: "Arama uygulaması bulunamadı"}"
        }
    }

    fun openExternalApp(packageName: String?, fallbackUrl: String?, label: String): String {
        if (!packageName.isNullOrBlank()) {
            val launch = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launch != null) {
                launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launch)
                return "$label açılıyor..."
            }
        }
        if (!fallbackUrl.isNullOrBlank()) {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            return try {
                context.startActivity(intent)
                "$label web sürümü açılıyor..."
            } catch (e: Exception) {
                "$label açılamadı."
            }
        }
        return "$label cihazda bulunamadı."
    }
}
