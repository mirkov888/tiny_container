// MoraFix.kt -- Mora Tiny Container, fork of tiny_container (GPL-3.0)
// Copyright (C) 2026 Caten Hu, Mora modifications 2027
package com.fct.tc4

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.util.Log
import androidx.core.content.FileProvider
import java.io.File
import java.io.FileInputStream
import java.net.ServerSocket
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.zip.GZIPInputStream

object MoraFix {
    private const val TAG = "MoraFix"

    fun logFile(context: Context): File {
        val dir = File(context.filesDir, "mora-logs").apply { mkdirs() }
        return File(dir, "boot-vnc.log")
    }

    @Synchronized
    fun log(context: Context, message: String) {
        Log.i(TAG, message)
        try {
            val stamp = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())
            logFile(context).appendText("[$stamp] $message\n")
        } catch (e: Exception) {
            Log.w(TAG, "log write failed", e)
        }
    }

    /** Preflight sebelum VNC dibuka. Mengembalikan baris OK/FAIL untuk log/status. */
    fun preflight(context: Context): List<String> {
        val out = mutableListOf<String>()
        val tmp = File(context.filesDir, "tmp").apply { mkdirs() }
        val sock = File(tmp, ".tiny.vnc")
        // Socket basi dari sesi lama dibersihkan hanya bila tidak ada proses container aktif
        if (sock.exists() && ContainerManager.activeCode == null) {
            val deleted = sock.delete()
            out += "socket basi dibersihkan: ${if (deleted) "OK" else "FAIL"}"
        } else {
            out += "socket VNC: ${if (sock.exists()) "ada" else "belum ada (menunggu server)"}"
        }
        val proot = File(context.applicationInfo.nativeLibraryDir, "lib__bin__proot-classic__.so")
        out += "proot binary: ${if (proot.isFile) "OK" else "FAIL tidak ditemukan"}"
        out += "port 5904: ${if (isPortFree(5904)) "bebas" else "dipakai (server TCP mungkin jalan)"}"
        out += kernelConfigReport()
        out.forEach { log(context, "preflight $it") }
        return out
    }

    fun isPortFree(port: Int): Boolean = try {
        ServerSocket(port).close(); true
    } catch (_: Exception) {
        false
    }

    private fun kernelConfigReport(): String {
        val needed = listOf(
            "CONFIG_SYSVIPC", "CONFIG_POSIX_MQUEUE", "CONFIG_FANOTIFY", "CONFIG_FHANDLE",
            "CONFIG_VT", "CONFIG_SECCOMP", "CONFIG_TMPFS", "CONFIG_PSI", "CONFIG_OVERLAY_FS"
        )
        return try {
            val text = GZIPInputStream(FileInputStream("/proc/config.gz"))
                .bufferedReader().readText()
            val missing = needed.filter { !text.contains("$it=y") }
            if (missing.isEmpty()) "kernel config: OK semua relevan nyala"
            else "kernel config kurang: ${missing.joinToString(", ")}"
        } catch (e: Exception) {
            "kernel config: SKIP tidak terbaca (${e.javaClass.simpleName})"
        }
    }

    /** Install Mora Launcher terbundel. Tidak mengubah default home. */
    fun installMoraLauncher(context: Context) {
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                !context.packageManager.canRequestPackageInstalls()
            ) {
                context.startActivity(
                    Intent(
                        Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
                        Uri.parse("package:${context.packageName}")
                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                )
                log(context, "install launcher: izin install diminta dulu")
                return
            }
            val out = File(context.cacheDir, "mora-launcher.apk")
            context.assets.open("mora-launcher.apk").use { input ->
                out.outputStream().use { input.copyTo(it) }
            }
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.mora.fileprovider", out
            )
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/vnd.android.package-archive")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            log(context, "install launcher: installer dibuka")
        } catch (e: Exception) {
            Log.e(TAG, "install launcher failed", e)
            log(context, "install launcher FAIL: ${e.message}")
        }
    }

    fun shareLog(context: Context) {
        try {
            val file = logFile(context)
            if (!file.exists()) file.writeText("Log Mora Tiny Container kosong.\n")
            val uri = FileProvider.getUriForFile(
                context, "${context.packageName}.mora.fileprovider", file
            )
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "Log Mora Tiny Container")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(
                Intent.createChooser(intent, "Bagikan log")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        } catch (e: Exception) {
            Log.e(TAG, "share log failed", e)
        }
    }
}
