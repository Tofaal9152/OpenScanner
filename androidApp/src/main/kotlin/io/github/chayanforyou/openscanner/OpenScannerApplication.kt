package io.github.chayanforyou.openscanner

import android.app.Application
import org.koin.android.ext.koin.androidContext

class OpenScannerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startOpenScanner { androidContext(this@OpenScannerApplication) }
    }
}
