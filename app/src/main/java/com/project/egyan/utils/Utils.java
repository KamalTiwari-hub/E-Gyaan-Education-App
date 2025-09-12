package com.project.egyan.utils;

import static com.project.egyan.utils.Variables.BANNER_ID;
import static com.project.egyan.utils.Variables.FAILURE_RESULT;
import static com.project.egyan.utils.Variables.FOLDER_URI_KEY;
import static com.project.egyan.utils.Variables.INTERSTITIAL_ID;
import static com.project.egyan.utils.Variables.PREFS_FILENAME;
import static com.project.egyan.utils.Variables.SHOW_ADS;
import static com.project.egyan.utils.Variables.SUCCESS_RESULT;
import static com.project.egyan.utils.Variables.TAG;

import android.app.Activity;
import android.content.ContentUris;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.os.Environment;
import android.provider.DocumentsContract;
import android.provider.MediaStore;
import android.util.Log;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.net.URL;

import android.Manifest;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.UriPermission;
import android.graphics.Color;
import android.graphics.drawable.ColorDrawable;
import android.net.ConnectivityManager;
import android.net.NetworkInfo;
import android.os.Build;
import android.view.View;
import android.view.Window;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;

import com.project.egyan.R;
import com.google.android.gms.ads.AdError;
import com.google.android.gms.ads.AdRequest;
import com.google.android.gms.ads.FullScreenContentCallback;
import com.google.android.gms.ads.LoadAdError;
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback;

import org.jetbrains.annotations.NotNull;

import java.util.List;

public class Utils {

    private static Dialog loadingDialog;

    public static String getPath(final Context context, final Uri uri) {

        // DocumentProvider
        if (DocumentsContract.isDocumentUri(context, uri)) {
            // ExternalStorageProvider
            if (isExternalStorageDocument(uri)) {
                final String docId = DocumentsContract.getDocumentId(uri);
                final String[] split = docId.split(":");
                final String type = split[0];

                if ("primary".equalsIgnoreCase(type)) {
                    return Environment.getExternalStorageDirectory() + "/" + split[1];
                }

                // TODO handle non-primary volumes
            }
            // DownloadsProvider
            else if (isDownloadsDocument(uri)) {

                final String id = DocumentsContract.getDocumentId(uri);
                final Uri contentUri = ContentUris.withAppendedId(
                        Uri.parse("content://downloads/public_downloads"), Long.valueOf(id));

                return getDataColumn(context, contentUri, null, null);
            }
            // MediaProvider
            else if (isMediaDocument(uri)) {
                final String docId = DocumentsContract.getDocumentId(uri);
                final String[] split = docId.split(":");
                final String type = split[0];

                Uri contentUri = null;
                if ("image".equals(type)) {
                    contentUri = MediaStore.Images.Media.EXTERNAL_CONTENT_URI;
                } else if ("video".equals(type)) {
                    contentUri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
                } else if ("audio".equals(type)) {
                    contentUri = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
                }

                final String selection = "_id=?";
                final String[] selectionArgs = new String[]{
                        split[1]
                };

                return getDataColumn(context, contentUri, selection, selectionArgs);
            }
        }
        // MediaStore (and general)
        else if ("content".equalsIgnoreCase(uri.getScheme())) {
            return getDataColumn(context, uri, null, null);
        }
        // File
        else if ("file".equalsIgnoreCase(uri.getScheme())) {
            return uri.getPath();
        }

        return null;
    }

    public static String getDataColumn(Context context, Uri uri, String selection,
                                       String[] selectionArgs) {

        Cursor cursor = null;
        final String column = "_data";
        final String[] projection = {
                column
        };

        try {
            cursor = context.getContentResolver().query(uri, projection, selection, selectionArgs,
                    null);
            if (cursor != null && cursor.moveToFirst()) {
                final int column_index = cursor.getColumnIndexOrThrow(column);
                return cursor.getString(column_index);
            }
        } finally {
            if (cursor != null)
                cursor.close();
        }
        return null;
    }

    public static boolean isExternalStorageDocument(Uri uri) {
        return "com.android.externalstorage.documents".equals(uri.getAuthority());
    }

    public static boolean isDownloadsDocument(Uri uri) {
        return "com.android.providers.downloads.documents".equals(uri.getAuthority());
    }

    public static boolean isMediaDocument(Uri uri) {
        return "com.android.providers.media.documents".equals(uri.getAuthority());
    }

    public static Integer downloadFileFromServer(String filename, String urlString) {
        BufferedInputStream in = null;
        FileOutputStream fout = null;
        try {
            URL url = new URL(urlString);

            in = new BufferedInputStream(url.openStream());
            fout = new FileOutputStream(filename);

            byte[] data = new byte[1024];
            int count;
            while ((count = in.read(data, 0, 1024)) != -1) {
                fout.write(data, 0, count);
                Log.d(TAG, "downloadFileFromServer COUNT: " + count);
            }
            in.close();
            fout.close();
            return SUCCESS_RESULT;
        } catch (IOException e) {
            Log.d(TAG, "downloadFileFromServer Error : " + e.getMessage());
            return FAILURE_RESULT;
        }
    }

    public static boolean checkPermissionAccess(Context context, String permission) {
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED;
    }

    public static boolean makeDir(String path) {
        File mediaStorageDir = new File(path);
        if (!mediaStorageDir.exists()) {
            if (!mediaStorageDir.mkdirs()) {
                Log.d(TAG, "failed to create directory");
                return false;
            } else {
                Log.d(TAG, "Directory created.");
                return true;
            }
        } else {
            Log.d(TAG, "Directory Already Exists.");
            return true;
        }
    }

    public static void requestPermission(Activity activity, String[] permissions, int REQUEST_CODE) {
        ActivityCompat.requestPermissions(activity, permissions, REQUEST_CODE);
    }

    public static boolean checkInternetConnection(Activity activity) {
        try {
            ConnectivityManager connectivityManager = (ConnectivityManager) activity.getSystemService(Context.CONNECTIVITY_SERVICE);
            if (connectivityManager.getNetworkInfo(ConnectivityManager.TYPE_MOBILE).getState() == NetworkInfo.State.CONNECTED ||
                    connectivityManager.getNetworkInfo(ConnectivityManager.TYPE_WIFI).getState() == NetworkInfo.State.CONNECTED) {
                //we are connected to a network
                return true;
            } else {
                //we are not connected to a network
                Toast.makeText(activity, "No Internet Connection.", Toast.LENGTH_SHORT).show();
                return false;
            }
        } catch (Exception e) {
            Log.d(TAG, "onCreate: " + e.getMessage());
            return false;
        }
    }

    public static void setFolderUri(Context context, String value) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(PREFS_FILENAME, Context.MODE_PRIVATE);
        sharedPreferences.edit().putString(FOLDER_URI_KEY, value).apply();
    }

    public static String getFolderUri(Context context) {
        return context.getSharedPreferences(PREFS_FILENAME, Context.MODE_PRIVATE).getString(FOLDER_URI_KEY, "");
    }

    public static boolean arePermissionsGranted(String uriString, Context context) {
        List<UriPermission> list = context.getContentResolver().getPersistedUriPermissions();
        for (UriPermission permission : list) {
            String persistedUriString = permission.getUri().toString();
            Log.d(TAG, "comparing $persistedUriString and $uriString");
            if (persistedUriString.equals(uriString) && permission.isWritePermission() && permission.isReadPermission()) {
                Log.d(TAG, "permission ok");
                return true;
            }
        }
        return false;
    }

    public static void releasePermissions(Context context, Uri uri) {
        int flags = Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_WRITE_URI_PERMISSION;
        context.getContentResolver().releasePersistableUriPermission(uri, flags);
        //we should remove this uri from our shared prefs, so we can start over again next time
        setFolderUri(context, "");
    }

    public static void openDocumentTree(Activity context, int REQUEST_CODE) {
        Toast.makeText(context, "Please Select A Folder For The App To Use And Save Files", Toast.LENGTH_SHORT).show();
        Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT_TREE);
        intent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION
                | Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
                | Intent.FLAG_GRANT_PREFIX_URI_PERMISSION);
        context.startActivityForResult(intent, REQUEST_CODE);
    }

    public static boolean checkPermissions(Activity activity, int REQUEST_CODE) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (activity.checkSelfPermission(Manifest.permission.SET_WALLPAPER) == PackageManager.PERMISSION_DENIED
                    || activity.checkSelfPermission(Manifest.permission.BIND_WALLPAPER) == PackageManager.PERMISSION_DENIED
                    || activity.checkSelfPermission(Manifest.permission.SET_WALLPAPER_HINTS) == PackageManager.PERMISSION_DENIED) {

                String[] permission = {Manifest.permission.WRITE_EXTERNAL_STORAGE, Manifest.permission.BIND_WALLPAPER, Manifest.permission.READ_EXTERNAL_STORAGE, Manifest.permission.SET_WALLPAPER, Manifest.permission.INTERNET, Manifest.permission.SET_WALLPAPER_HINTS};

                activity.requestPermissions(permission, REQUEST_CODE);
                return false;
            } else {
                return true;
            }
        } else {
            return true;
        }
    }

    public static void transparentStatusBar(Window window) {
        setWindowFlag(window, WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS, true);
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN);
        if (Build.VERSION.SDK_INT >= 21) {
            setWindowFlag(window, WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS, false);
            window.setStatusBarColor(Color.TRANSPARENT);
        }
    }

    public static void transparentStatusAndNavigation(Window window) {
        window.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LAYOUT_STABLE | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION);
        setWindowFlag(window, (WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS | WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION), false);
        window.setStatusBarColor(Color.TRANSPARENT);
        window.setNavigationBarColor(Color.TRANSPARENT);
    }

    private static void setWindowFlag(Window window, int bits, Boolean on) {
        WindowManager.LayoutParams winParams = window.getAttributes();
        if (on) {
            winParams.flags |= bits;
        } else {
            winParams.flags &= ~bits;
        }
        window.setAttributes(winParams);
    }

    public static void showAdsLoading(Context context, boolean cancelable, boolean cancelOnTouchOutside) {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            cancelLoading();
        }
        loadingDialog = new Dialog(context);
        loadingDialog.setContentView(R.layout.ads_loading_view);
        try {
            loadingDialog.getWindow().setDimAmount(0);
            loadingDialog.getWindow().setBackgroundDrawable(new ColorDrawable(Color.TRANSPARENT));
        } catch (Exception e) {
            Log.d(TAG, "showLoading: " + e.getMessage());
        }
        loadingDialog.setCanceledOnTouchOutside(cancelOnTouchOutside);
        loadingDialog.setCancelable(cancelable);
        loadingDialog.show();
    }

    public static void cancelLoading() {
        if (loadingDialog != null && loadingDialog.isShowing()) {
            try {
                loadingDialog.cancel();
                loadingDialog = null;
            } catch (Exception e) {
                Log.d(TAG, "cancelLoading: " + e.getMessage());
            }
        }
    }

    public interface InterstitialAdsCallback {
        void onAdLoaded();

        void onAdDismissed(boolean failedToLoad);
    }

    public static void loadBannerAd(Activity activity, LinearLayout layout) {
        if (SHOW_ADS && SharedPrefsManager.getShowAds(activity)) {
            com.google.android.gms.ads.AdView admobAdView = new com.google.android.gms.ads.AdView(activity);
            admobAdView.setAdSize(com.google.android.gms.ads.AdSize.BANNER);
            admobAdView.setAdUnitId(BANNER_ID);
            AdRequest adRequest = new AdRequest.Builder().build();
            admobAdView.loadAd(adRequest);
            admobAdView.setAdListener(new com.google.android.gms.ads.AdListener() {
                @Override
                public void onAdFailedToLoad(@NonNull @NotNull LoadAdError loadAdError) {
                    super.onAdFailedToLoad(loadAdError);
                    Log.d(TAG, "onAdFailedToLoad: " + loadAdError.getMessage());
                    layout.setVisibility(View.GONE);
                }

                @Override
                public void onAdLoaded() {
                    super.onAdLoaded();
                    Log.d(TAG, "onAdLoaded: ");
                    layout.setVisibility(View.VISIBLE);
                }
            });
            layout.addView(admobAdView);
        } else {
            layout.setVisibility(View.GONE);
        }
    }

    public static void showInterstitialAdWithLoading(Activity activity, InterstitialAdsCallback callback) {
        if (SHOW_ADS && SharedPrefsManager.getShowAds(activity)) {
            Utils.showAdsLoading(activity, false, false);
            AdRequest intersAdRequest = new AdRequest.Builder().build();
            com.google.android.gms.ads.interstitial.InterstitialAd.load(
                    activity,
                    INTERSTITIAL_ID,
                    intersAdRequest,
                    new InterstitialAdLoadCallback() {
                        @Override
                        public void onAdLoaded(@NonNull @NotNull com.google.android.gms.ads.interstitial.InterstitialAd interstitialAd) {
                            super.onAdLoaded(interstitialAd);
                            Log.d(TAG, "onAdLoaded: ");
                            if (callback != null) {
                                callback.onAdLoaded();
                            }
                            Utils.cancelLoading();
                            interstitialAd.setFullScreenContentCallback(new FullScreenContentCallback() {
                                @Override
                                public void onAdFailedToShowFullScreenContent(@NonNull @NotNull AdError adError) {
                                    super.onAdFailedToShowFullScreenContent(adError);
                                    Log.d(TAG, "onAdFailedToShowFullScreenContent: " + adError);
                                    if (callback != null) {
                                        callback.onAdDismissed(true);
                                    }
                                }

                                @Override
                                public void onAdDismissedFullScreenContent() {
                                    super.onAdDismissedFullScreenContent();
                                    Log.d(TAG, "onAdDismissedFullScreenContent: ");
                                    if (callback != null) {
                                        callback.onAdDismissed(false);
                                    }
                                }
                            });
                            interstitialAd.show(activity);
                        }

                        @Override
                        public void onAdFailedToLoad(@NonNull @NotNull LoadAdError loadAdError) {
                            super.onAdFailedToLoad(loadAdError);
                            Log.d(TAG, "onAdFailedToLoad: " + loadAdError.getMessage());
                            Utils.cancelLoading();
                            if (callback != null) {
                                callback.onAdDismissed(true);
                            }
                        }
                    }
            );
        } else {
            if (callback != null) {
                callback.onAdDismissed(false);
            }
        }
    }

}
