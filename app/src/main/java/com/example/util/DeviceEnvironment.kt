package com.example.util

import android.os.Build
import java.io.File

object DeviceEnvironment {

    fun isEmulator(): Boolean {
        val hasEmulatorKernelPipe = runCatching {
            File("/dev/qemu_pipe").exists() || File("/dev/goldfish_pipe").exists()
        }.getOrDefault(false)

        return hasEmulatorKernelPipe || matchesEmulatorSignature(
            fingerprint = Build.FINGERPRINT.orEmpty(),
            model = Build.MODEL.orEmpty(),
            manufacturer = Build.MANUFACTURER.orEmpty(),
            brand = Build.BRAND.orEmpty(),
            device = Build.DEVICE.orEmpty(),
            hardware = Build.HARDWARE.orEmpty(),
            board = Build.BOARD.orEmpty(),
            product = Build.PRODUCT.orEmpty()
        )
    }

    internal fun matchesEmulatorSignature(
        fingerprint: String,
        model: String,
        manufacturer: String,
        brand: String,
        device: String,
        hardware: String,
        board: String,
        product: String
    ): Boolean {
        val matchesFingerprint = fingerprint.contains("generic", ignoreCase = true) ||
            fingerprint.contains("emulator", ignoreCase = true) ||
            fingerprint.contains("sdk_gphone", ignoreCase = true) ||
            fingerprint.contains("aosp_cf", ignoreCase = true) ||
            fingerprint.contains("vsoc", ignoreCase = true)

        val matchesModel = model.contains("google_sdk", ignoreCase = true) ||
            model.contains("Emulator", ignoreCase = true) ||
            model.contains("Android SDK built for", ignoreCase = true) ||
            model.contains("sdk_gphone", ignoreCase = true) ||
            model.contains("Cuttlefish", ignoreCase = true) ||
            model.contains("Droid4X", ignoreCase = true)

        val matchesHardware = hardware.contains("goldfish", ignoreCase = true) ||
            hardware.contains("ranchu", ignoreCase = true) ||
            hardware.contains("cutf", ignoreCase = true) ||
            hardware.contains("vsoc", ignoreCase = true) ||
            hardware.contains("vbox86", ignoreCase = true)

        val matchesBoard = board.contains("goldfish", ignoreCase = true) ||
            board.contains("ranchu", ignoreCase = true) ||
            board.contains("cutf", ignoreCase = true) ||
            board.contains("vsoc", ignoreCase = true)

        val matchesProduct = product == "sdk" ||
            product == "google_sdk" ||
            product.contains("sdk_gphone", ignoreCase = true) ||
            product.contains("sdk_x86", ignoreCase = true) ||
            product.contains("vbox86p", ignoreCase = true) ||
            product.contains("emulator", ignoreCase = true) ||
            product.contains("simulator", ignoreCase = true) ||
            product.startsWith("cf_", ignoreCase = true) ||
            product.startsWith("aosp_cf", ignoreCase = true)

        val matchesManufacturer = manufacturer.contains("Genymotion", ignoreCase = true)
        val matchesBrandDevice = (brand.startsWith("generic", ignoreCase = true) &&
            device.startsWith("generic", ignoreCase = true)) ||
            device.startsWith("vsoc", ignoreCase = true) ||
            device.contains("emulator", ignoreCase = true)

        return matchesFingerprint ||
            matchesModel ||
            matchesHardware ||
            matchesBoard ||
            matchesProduct ||
            matchesManufacturer ||
            matchesBrandDevice
    }
}
