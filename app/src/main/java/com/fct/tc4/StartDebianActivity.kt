// StartDebianActivity.kt -- Mora Tiny Container, fork of tiny_container (GPL-3.0)
package com.fct.tc4

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import com.fct.tc4.ui.main.MainActivity

/**
 * Deep link publik untuk Mora Launcher (geser kanan di home):
 * action "com.mora.tinycontainer.START_DEBIAN", category DEFAULT.
 * Langsung memulai sesi Debian default dan membuka VNC-nya.
 * Aman dipanggil berulang: bila sesi sudah jalan, langsung ke VNC.
 */
class StartDebianActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MoraFix.log(this, "START_DEBIAN dipanggil")
        startActivity(
            Intent(this, MainActivity::class.java).apply {
                action = ACTION_START_DEBIAN
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP
                )
            }
        )
        finish()
    }

    companion object {
        const val ACTION_START_DEBIAN = "com.mora.tinycontainer.START_DEBIAN"
    }
}
