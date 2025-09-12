package com.project.egyan.utils;

import android.content.Context;
import android.content.SharedPreferences;

import com.project.egyan.R;

public class SharedPrefsManager {

    public static boolean getSpeakEnabled(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean(context.getString(R.string.enableSpeak), false);
    }

    public static void setSpeakEnabled(Context context, boolean speak) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        editor.putBoolean(context.getString(R.string.enableSpeak), speak).apply();
    }

    public static boolean getIsPremiumUser(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean(context.getString(R.string.premiumUser), false);
    }

    public static void setIsPremiumUser(Context context, boolean speak) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        editor.putBoolean(context.getString(R.string.premiumUser), speak).apply();
    }

    public static void setShowAds(Context context, boolean showAds) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        editor.putBoolean(context.getString(R.string.showAds), showAds).apply();
    }

    public static boolean getShowAds(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean(context.getString(R.string.showAds), true);
    }

    public static void setAllowDownload(Context context, boolean showAds) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        editor.putBoolean(context.getString(R.string.allowDownload), showAds).apply();
    }

    public static boolean getAllowDownload(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        return sharedPreferences.getBoolean(context.getString(R.string.allowDownload), false);
    }

    public static void setTime(Context context, String key, int value) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();

        editor.putInt(key, value).apply();
    }

    public static int getTime(Context context, String key) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        return sharedPreferences.getInt(key, 0);
    }

    public static void setBookmark(Context context, String value) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = sharedPreferences.edit();
        editor.putString("Bookmarks", value).apply();
    }

    public static String getBookmark(Context context) {
        SharedPreferences sharedPreferences = context.getSharedPreferences(context.getString(R.string.myPrefs), Context.MODE_PRIVATE);
        return sharedPreferences.getString("Bookmarks", "");
    }
}
