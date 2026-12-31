package io.github.chayanforyou.rescanner

import android.app.Application
import org.koin.android.ext.koin.androidContext

class ReScannerApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        startReScanner { androidContext(this@ReScannerApplication) }
    }
}
