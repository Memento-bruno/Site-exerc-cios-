package br.com.rumoaos5km.data.scale

import android.Manifest
import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanFilter
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.Context
import android.os.Build
import android.os.ParcelUuid
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

/** Escuta os anúncios Bluetooth da balança enquanto a tela de pesagem está aberta. */
object ScaleScanner {
    private val uuid = ParcelUuid.fromString(MiScaleParser.SERVICE_UUID)

    /** Permissões de Bluetooth que o Android pede em tempo de execução. */
    val permissions: Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            arrayOf(Manifest.permission.BLUETOOTH_SCAN)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }

    fun isBluetoothOn(context: Context): Boolean =
        context.getSystemService(BluetoothManager::class.java)?.adapter?.isEnabled == true

    @SuppressLint("MissingPermission") // quem chama confere a permissão antes
    fun frames(context: Context): Flow<ScaleFrame> = callbackFlow {
        val scanner = context.getSystemService(BluetoothManager::class.java)?.adapter?.bluetoothLeScanner
        if (scanner == null) {
            close(IllegalStateException("Bluetooth desligado"))
            return@callbackFlow
        }
        val callback = object : ScanCallback() {
            override fun onScanResult(callbackType: Int, result: ScanResult) {
                val data = result.scanRecord?.getServiceData(uuid) ?: return
                MiScaleParser.parse(data)?.let { trySend(it) }
            }

            override fun onScanFailed(errorCode: Int) {
                close(IllegalStateException("Falha no Bluetooth ($errorCode)"))
            }
        }
        // Só entrega anúncios da balança (serviço 0x181B); o resto, como o anel, é ignorado pelo próprio chip.
        val filters = listOf(ScanFilter.Builder().setServiceData(uuid, ByteArray(0), ByteArray(0)).build())
        val settings = ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_BALANCED).build()
        scanner.startScan(filters, settings, callback)
        awaitClose { runCatching { scanner.stopScan(callback) } }
    }
}
