package com.yorushika.player

import android.os.Bundle
import com.getcapacitor.BridgeActivity

class MainActivity : BridgeActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        registerPlugin(YorushikaAudioPlugin::class.java)
        super.onCreate(savedInstanceState)
    }
}
