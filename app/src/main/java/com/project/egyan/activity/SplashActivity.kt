package com.project.egyan.activity

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import com.android.billingclient.api.*
import com.androidnetworking.AndroidNetworking
import com.androidnetworking.common.Priority
import com.androidnetworking.error.ANError
import com.androidnetworking.interfaces.JSONObjectRequestListener
import com.project.egyan.databinding.ActivitySplashBinding
import com.project.egyan.utils.SharedPrefsManager
import com.project.egyan.utils.Variables
import com.project.egyan.utils.Variables.TAG
import com.google.android.gms.ads.MobileAds
import com.onesignal.OneSignal
import com.onesignal.debug.LogLevel
import com.onesignal.notifications.INotificationLifecycleListener
import com.onesignal.notifications.INotificationWillDisplayEvent
import com.onesignal.notifications.IPermissionObserver
import com.onesignal.user.subscriptions.IPushSubscriptionObserver
import com.onesignal.user.subscriptions.PushSubscriptionChangedState
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.*

class SplashActivity : AppCompatActivity(), PurchasesUpdatedListener {

    lateinit var binding: ActivitySplashBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        binding = ActivitySplashBinding.inflate(layoutInflater)
        setContentView(binding.root)

        getSettings()
    }

    private fun getSettings() {
        AndroidNetworking.get(Variables.AIRTABLE_SETTINGS_TABLE_URL)
            .addHeaders("Authorization", "Bearer " + Variables.API_KEY)
            .setTag("GetSettings")
            .setPriority(Priority.LOW)
            .build()
            .getAsJSONObject(object : JSONObjectRequestListener {
                override fun onResponse(response: JSONObject?) {
                    if (response != null) {
                        val records: JSONArray = response.getJSONArray("records")

                        if (records.length() > 0) {
                            val fields = records.getJSONObject(0).getJSONObject("fields")

                            Variables.SHOW_ADS = fields.getInt("Show Admob Ads") == 1
                            Variables.ONESIGNAL_APP_ID = fields.getString("OneSignal App ID")
                            Variables.ADMOB_APP_ID = fields.getString("Admob App ID")
                            Variables.BANNER_ID = fields.getString("Banner Ad ID")
                            Variables.INTERSTITIAL_ID = fields.getString("Interstitial Ad ID")
                            Variables.PRIVACY_POLICY_URL = fields.getString("Privacy Policy")
                            Variables.SUBSCRIPTION_KEY = fields.getString("Subscription Key")
                            Variables.MORE_APPS_URL = fields.getString("More Apps Url")
                            Variables.CONTACT_MESSAGE = fields.getString("Contact Us Message")
                            Variables.ENABLE_SUBSCRIPTION =
                                fields.getInt("Enable Subscription") != 0
                        } else {
                            Toast.makeText(
                                this@SplashActivity,
                                "We Are Unable To Import Settings",
                                Toast.LENGTH_SHORT
                            ).show()
                        }

                        try {
                            val ai =
                                packageManager.getApplicationInfo(
                                    packageName,
                                    PackageManager.GET_META_DATA
                                )
                            val bundle = ai.metaData
                            val myApiKey =
                                bundle.getString("com.google.android.gms.ads.APPLICATION_ID")
                            Log.d(TAG, "Name Found: $myApiKey")
                            ai.metaData.putString(
                                "com.google.android.gms.ads.APPLICATION_ID",
                                Variables.ADMOB_APP_ID
                            ) //you can replace your key APPLICATION_ID here
                            val ApiKey =
                                bundle.getString("com.google.android.gms.ads.APPLICATION_ID")
                            Log.d(TAG, "ReNamed Found: $ApiKey")
                        } catch (e: PackageManager.NameNotFoundException) {
                            Log.d(TAG, "Failed to load meta-data, NameNotFound: " + e.message)
                        } catch (e: NullPointerException) {
                            Log.d(TAG, "Failed to load meta-data, NullPointer: " + e.message)
                        } catch (e: Exception) {
                            Log.d(TAG, "Error $e")
                        }
                        MobileAds.initialize(
                            applicationContext
                        ) { initializationStatus ->
                            val statusMap = initializationStatus.adapterStatusMap
                            for (adapterClass in statusMap.keys) {
                                val status = statusMap[adapterClass]
                                Log.d(
                                    TAG, String.format(
                                        "Adapter name: %s, Description: %s, Latency: %d",
                                        adapterClass, status?.description, status?.latency
                                    )
                                )
                            }
                        }

                        OneSignal.Debug.logLevel = LogLevel.VERBOSE
                        OneSignal.initWithContext(applicationContext, Variables.ONESIGNAL_APP_ID)

                        CoroutineScope(Dispatchers.IO).launch {
                            OneSignal.Notifications.requestPermission(true)
                        }

                        checkIfUserHasSubscription(this@SplashActivity)
                    }
                }

                override fun onError(anError: ANError?) {
                    Log.d(TAG, "onError: ${anError?.message}")
                    Toast.makeText(
                        this@SplashActivity,
                        "We Are Unable To Import Settings",
                        Toast.LENGTH_SHORT
                    ).show()
                }

            })
    }

    private fun checkIfUserHasSubscription(context: Context) {
        val billingClient =
            BillingClient.newBuilder(context).enablePendingPurchases().setListener(this).build()
        billingClient.startConnection(object : BillingClientStateListener {
            override fun onBillingSetupFinished(billingResult: BillingResult) {
                val purchasesResult = billingClient.queryPurchasesAsync(
                    BillingClient.SkuType.SUBS
                ) { billingResult1, purchasesList ->
                    if (billingResult1.responseCode == BillingClient.BillingResponseCode.OK &&
                        Objects.requireNonNull(purchasesList).isNotEmpty()
                    ) {
                        // User Has Active Subscription
                        Log.d(TAG, "onBillingSetupFinished: hasActiveSubscription=TRUE")
                        SharedPrefsManager.setShowAds(this@SplashActivity, false)
                        SharedPrefsManager.setSpeakEnabled(this@SplashActivity, true)
                        SharedPrefsManager.setAllowDownload(this@SplashActivity, true)
                        SharedPrefsManager.setIsPremiumUser(this@SplashActivity, true)
                    } else {
                        Log.d(TAG, "onBillingSetupFinished: hasActiveSubscription=FALSE")
                        SharedPrefsManager.setShowAds(this@SplashActivity, true)
                        SharedPrefsManager.setSpeakEnabled(this@SplashActivity, false)
                        SharedPrefsManager.setAllowDownload(this@SplashActivity, false)
                        SharedPrefsManager.setIsPremiumUser(this@SplashActivity, false)
                    }
                    startActivity()
                }
            }

            override fun onBillingServiceDisconnected() {
                // Try to restart the connection on the next request to
                // Google Play by calling the startConnection() method.
                Log.d("billingprocess", "onBillingServiceDisconnected")
            }
        })
    }

    private fun startActivity() {
        val intent = Intent(this@SplashActivity, MainActivity::class.java)
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        startActivity(intent)
        finish()
    }

    override fun onBackPressed() {
        super.onBackPressed()
        finish()
    }

    override fun onPurchasesUpdated(billingResult: BillingResult, list: List<Purchase>?) {
        Log.d(TAG, "onPurchasesUpdated: ")
    }

}