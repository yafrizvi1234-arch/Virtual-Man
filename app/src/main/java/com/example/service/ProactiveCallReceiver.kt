package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.agent.ProactiveCallScheduler

class ProactiveCallReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    if (!ProactiveCallScheduler.isEnabled(context)) return
    ProactiveCallScheduler.triggerCallNow(context, isManualPreview = false)
    // Naturally schedule the next spontaneous moment
    ProactiveCallScheduler.scheduleNextSpontaneousCall(context)
  }
}
