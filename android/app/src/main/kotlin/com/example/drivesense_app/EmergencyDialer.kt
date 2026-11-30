package com.example.drivesense_app
import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle
import android.telecom.TelecomManager

object EmergencyDialer {
    fun request(context:Context,number:String):String {
        val target=number.replace(" ","")
        if(!EmergencyPolicy.validNumber(target)) return "invalid_contact"
        if(context.checkSelfPermission(Manifest.permission.CALL_PHONE)!=PackageManager.PERMISSION_GRANTED) return "permission_missing"
        return try {
            val telecom=context.getSystemService(Context.TELECOM_SERVICE) as? TelecomManager ?: return "unavailable"
            telecom.placeCall(Uri.fromParts("tel",target,null),Bundle().apply {
                putBoolean(TelecomManager.EXTRA_START_CALL_WITH_SPEAKERPHONE,true)
            })
            "requested"
        } catch(_:Exception) { "blocked" }
    }
}

