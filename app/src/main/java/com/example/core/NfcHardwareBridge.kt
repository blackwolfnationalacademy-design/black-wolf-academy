package com.example.core

import android.content.Context
import android.content.Intent
import android.nfc.NfcAdapter
import android.nfc.Tag
import android.os.Build

data class NfcDeviceCapability(
  val hardwareSupported: Boolean,
  val adapterEnabled: Boolean,
)

object NfcHardwareBridge {
  fun inspectCapability(context: Context): NfcDeviceCapability {
    val adapter = NfcAdapter.getDefaultAdapter(context)
    return NfcDeviceCapability(
      hardwareSupported = adapter != null,
      adapterEnabled = adapter?.isEnabled == true,
    )
  }

  @Suppress("DEPRECATION")
  fun extractTagUidHex(intent: Intent?): String? {
    if (intent == null) return null
    val action = intent.action ?: return null
    if (
      action != NfcAdapter.ACTION_TAG_DISCOVERED &&
        action != NfcAdapter.ACTION_TECH_DISCOVERED &&
        action != NfcAdapter.ACTION_NDEF_DISCOVERED
    ) {
      return null
    }
    val tag: Tag? =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent.getParcelableExtra(NfcAdapter.EXTRA_TAG, Tag::class.java)
      } else {
        intent.getParcelableExtra(NfcAdapter.EXTRA_TAG)
      }
    val bytes = tag?.id ?: return null
    return bytes.joinToString(":") { "%02X".format(it) }
  }
}
