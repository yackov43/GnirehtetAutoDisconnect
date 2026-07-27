package com.example.gnirehtetautodisconnect

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log

/** Sends control intents to the installed Gnirehtet Android client. */
object GnirehtetController {
    fun start(context: Context): Boolean = sendAction(context, "START")

    fun stop(context: Context): Boolean {
        return sendAction(context, "STOP")
    }

    private fun sendAction(context: Context, action: String): Boolean {
        return try {
            val controlIntent = Intent("com.genymobile.gnirehtet.$action").apply {
                component = ComponentName(
                    "com.genymobile.gnirehtet",
                    "com.genymobile.gnirehtet.GnirehtetActivity",
                )
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(controlIntent)
            Log.d("GnirehtetController", "$action intent sent successfully")
            true
        } catch (e: Exception) {
            Log.e("GnirehtetController", "Failed to send Gnirehtet $action intent", e)
            false
        }
    }
}
