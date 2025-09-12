package com.project.egyan.utils;

import android.app.Activity;
import android.app.Dialog;
import android.view.Window;

import com.project.egyan.R;

public class Loading {
    Dialog dialog;

    public void showDialog(Activity activity) {
        dialog = new Dialog(activity);
        dialog.requestWindowFeature(Window.FEATURE_NO_TITLE);
        dialog.setCancelable(false);
        dialog.setCanceledOnTouchOutside(false);
        dialog.setContentView(R.layout.loading);
        dialog.show();
    }

    public void dismiss() {
        if (dialog!=null){
            if (dialog.isShowing()){
                dialog.cancel();
            }
        }
    }
}
