package com.project.egyan.utils;

import static com.android.billingclient.api.BillingClient.BillingResponseCode.OK;
import static com.android.billingclient.api.BillingClient.SkuType.SUBS;
import static com.project.egyan.utils.Variables.TAG;

import android.app.Activity;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import androidx.annotation.Nullable;

import com.android.billingclient.api.AcknowledgePurchaseParams;
import com.android.billingclient.api.AcknowledgePurchaseResponseListener;
import com.android.billingclient.api.BillingClient;
import com.android.billingclient.api.BillingClientStateListener;
import com.android.billingclient.api.BillingFlowParams;
import com.android.billingclient.api.BillingResult;
import com.android.billingclient.api.Purchase;
import com.android.billingclient.api.PurchasesResponseListener;
import com.android.billingclient.api.PurchasesUpdatedListener;
import com.android.billingclient.api.SkuDetails;
import com.android.billingclient.api.SkuDetailsParams;
import com.android.billingclient.api.SkuDetailsResponseListener;

import java.util.ArrayList;
import java.util.List;

public class BillingManager implements PurchasesUpdatedListener {

    private BillingClient billingClient;
    private final ArrayList<String> skuList = new ArrayList<>();
    Activity context;
    BillingFlowParams billingFlowParams;
    BillingCallbacks billingCallbacks;
    Handler uiHandler = new Handler(Looper.getMainLooper());

    public interface BillingCallbacks {
        void onPurchaseSuccess();
    }

    public BillingManager(Activity context, BillingCallbacks billingCallbacks) {
        if (!Variables.ENABLE_SUBSCRIPTION || SharedPrefsManager.getIsPremiumUser(context)) {
            return;
        }
        this.context = context;
        this.billingCallbacks = billingCallbacks;
        skuList.add(Variables.SUBSCRIPTION_KEY);
        setUpBillingClient();
    }

    private void setUpBillingClient() {
        billingClient = BillingClient.newBuilder(context).enablePendingPurchases().setListener(this).build();
        billingClient.startConnection(new BillingClientStateListener() {
            @Override
            public void onBillingSetupFinished(BillingResult billingResult) {
                Log.d(TAG, "onBillingSetupFinished: ");
                if (billingResult.getResponseCode() == OK) {
                    loadAllSkus();
                }
            }

            @Override
            public void onBillingServiceDisconnected() {
                Log.d(TAG, "onBillingServiceDisconnected: ");
            }
        });
    }

    private void loadAllSkus() {
        Log.d(TAG, "loadAllSkus: ");
        if (billingClient.isReady()) {
            billingClient.queryPurchasesAsync(SUBS, new PurchasesResponseListener() {
                @Override
                public void onQueryPurchasesResponse(BillingResult billingResult, List<Purchase> purchases) {
                    if (billingResult.getResponseCode() == OK
                            && purchases != null) {
                        for (Purchase purchase : purchases) {
                            handlePurchase(purchase);
                        }
                    }
                }
            });
        }
    }

    public void startPurchase() {
        if (!SharedPrefsManager.getIsPremiumUser(context)) {
            SkuDetailsParams params = SkuDetailsParams.newBuilder()
                    .setSkusList(skuList)
                    .setType(SUBS)
                    .build();
            billingClient.querySkuDetailsAsync(params, new SkuDetailsResponseListener() {
                @Override
                public void onSkuDetailsResponse(BillingResult billingResult, List<SkuDetails> skuDetailsList) {
                    Log.d(TAG, "onSkuDetailsResponse: ");
                    if (billingResult.getResponseCode() == OK) {
                        Log.d(TAG, "onSkuDetailsResponse: skuDetailsList Size = " + skuDetailsList.size());
                        for (Object skuDetailsObject : skuDetailsList) {
                            final SkuDetails skuDetails = (SkuDetails) skuDetailsObject;
                            Log.d(TAG, "onSkuDetailsResponse: " + skuDetails.getSku().equals(Variables.SUBSCRIPTION_KEY));
                            if (skuDetails.getSku().equals(Variables.SUBSCRIPTION_KEY)) {
                                billingFlowParams = BillingFlowParams.newBuilder().setSkuDetails(skuDetails).build();
                                billingClient.launchBillingFlow(context, billingFlowParams);
                            }
                        }
                    } else {
                        Log.d(TAG, "onSkuDetailsResponse: Error " + billingResult.getResponseCode());
                    }
                }
            });
        } else {
            onUserBecamePremium("You Are Already A Premium User");
        }
    }

    @Override
    public void onPurchasesUpdated(BillingResult billingResult, @Nullable List<Purchase> purchases) {
        Log.d(TAG, "onPurchasesUpdated: ");
        int responseCode = billingResult.getResponseCode();
        if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK
                && purchases != null) {
            for (Purchase purchase : purchases) {
                handlePurchase(purchase);
            }
        } else if (responseCode == BillingClient.BillingResponseCode.USER_CANCELED) {
            Toast.makeText(context, "Purchase Cancelled.", Toast.LENGTH_SHORT).show();
        } else if (responseCode == BillingClient.BillingResponseCode.ITEM_ALREADY_OWNED) {
            if (purchases != null) {
                Log.d(TAG, "onPurchasesUpdated: PURCHASES != NULL");
                for (Purchase purchase : purchases) {
                    handlePurchase(purchase);
                }
            } else {
                Log.d(TAG, "onPurchasesUpdated: PURCHASES == NULL");
                onUserBecamePremium("You Are Already A Premium User");
            }
        } else {
            Log.d(TAG, "Error : Other code " + responseCode);
            Toast.makeText(context, "Some Error Occurred. Response Code: " + responseCode, Toast.LENGTH_SHORT).show();
        }
    }

    private void handlePurchase(Purchase purchase) {
        Log.d(TAG, "handlePurchase: " + purchase);
        for (String sku : purchase.getSkus()) {
            if (sku.equals(Variables.SUBSCRIPTION_KEY)) {
                if (purchase.getPurchaseState() == Purchase.PurchaseState.PURCHASED) {
                    if (!purchase.isAcknowledged()) {
                        Log.d(TAG, "handlePurchase: Purchase Not Acknowledged");
                        Toast.makeText(context, "Please Wait While We Acknowledge The Purchase.", Toast.LENGTH_SHORT).show();
                        AcknowledgePurchaseParams acknowledgePurchaseParams =
                                AcknowledgePurchaseParams.newBuilder()
                                        .setPurchaseToken(purchase.getPurchaseToken())
                                        .build();
                        billingClient.acknowledgePurchase(acknowledgePurchaseParams, acknowledgePurchaseResponseListener);
                    } else {
                        Log.d(TAG, "handlePurchase: Purchase Acknowledged");
                        onUserBecamePremium("You Are A Premium User");
                    }
                } else if (purchase.getPurchaseState() == Purchase.PurchaseState.PENDING) {
                    Toast.makeText(context, "The Purchase is in pending state we will Inform You When It is Successful.", Toast.LENGTH_SHORT).show();
                } else if (purchase.getPurchaseState() == Purchase.PurchaseState.UNSPECIFIED_STATE) {
                    Toast.makeText(context, "The Purchase is in UNSPECIFIED_STATE state we will Inform You When It is Successful.", Toast.LENGTH_SHORT).show();
                }
            }
        }
    }

    AcknowledgePurchaseResponseListener acknowledgePurchaseResponseListener = new AcknowledgePurchaseResponseListener() {
        @Override
        public void onAcknowledgePurchaseResponse(BillingResult billingResult) {
            if (billingResult.getResponseCode() == BillingClient.BillingResponseCode.OK) {
                onUserBecamePremium("You Are A Premium User");
            } else {
                uiHandler.post(new Runnable() {
                    @Override
                    public void run() {
                        Toast.makeText(context, "Some Error Occurred. Response Code : " + billingResult.getResponseCode(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        }
    };

    public void onUserBecamePremium(String message) {
        uiHandler.post(new Runnable() {
            @Override
            public void run() {
                if (message.length() > 0) {
                    Toast.makeText(context, message, Toast.LENGTH_SHORT).show();
                }
                SharedPrefsManager.setShowAds(context,false);
                SharedPrefsManager.setSpeakEnabled(context,true);
                SharedPrefsManager.setAllowDownload(context,true);
                SharedPrefsManager.setIsPremiumUser(context,true);
                if (billingCallbacks != null) {
                    billingCallbacks.onPurchaseSuccess();
                }
            }
        });
    }

}