package com.project.egyan

import android.app.Application
import android.graphics.BitmapFactory
import android.util.Log
import com.androidnetworking.AndroidNetworking
import com.project.egyan.utils.Variables
import com.facebook.ads.AudienceNetworkAds
import com.tonyodev.fetch2.Fetch
import com.tonyodev.fetch2.Fetch.Impl.getInstance
import com.tonyodev.fetch2.FetchConfiguration

class ApplicationClass : Application() {

    override fun onCreate() {
        super.onCreate()
        AudienceNetworkAds.initialize(this)

        val options = BitmapFactory.Options()
        options.inPurgeable = true
        options.inPreferQualityOverSpeed = true
        AndroidNetworking.setBitmapDecodeOptions(options)
        AndroidNetworking.enableLogging()
        AndroidNetworking.initialize(this)
        AndroidNetworking.setConnectionQualityChangeListener { currentConnectionQuality, currentBandwidth ->
            Log.d(
                Variables.TAG,
                "onChange: currentConnectionQuality : $currentConnectionQuality currentBandwidth : $currentBandwidth"
            )
        }

        val fetchConfiguration: FetchConfiguration = FetchConfiguration.Builder(this)
            .setDownloadConcurrentLimit(3)
            .build()

        fetch = getInstance(fetchConfiguration)
    }

    companion object {

        @JvmStatic
        var fetch: Fetch? = null

    }
}