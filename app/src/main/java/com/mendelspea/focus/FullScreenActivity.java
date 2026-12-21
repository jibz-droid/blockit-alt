package com.mendelspea.focus;

import android.app.Activity;
import android.content.res.Configuration;
import android.graphics.Color;
import android.view.*;
import android.widget.*;

/** Some tablets ignore the manifest's resize opt-out. Keep controls out of
 * those windows without trying to alter the device's window manager. */
abstract class FullScreenActivity extends Activity {
    private TextView hint;
    private View content;
    Sheet sheet;
    final boolean windowed(){return isInMultiWindowMode()||isInPictureInPictureMode();}
    @Override public void setContentView(View content){
        this.content=content;
        super.setContentView(content);
        hint=null;
        checkSize();
    }
    private void checkSize(){
        if(content==null)return;
        if(windowed()){
            if(sheet!=null)sheet.dismiss();
            content.setVisibility(View.INVISIBLE);
            if(hint==null){
                hint=new TextView(this);
                hint.setText("Open Mendel’s Pea in full screen");
                hint.setGravity(Gravity.CENTER);hint.setTextColor(Color.WHITE);
                hint.setBackgroundColor(0xff191a18);hint.setTextSize(16);
                hint.setPadding(32,32,32,32);
                addContentView(hint,new ViewGroup.LayoutParams(-1,-1));
            }
            hint.setVisibility(View.VISIBLE);
        }else{
            content.setVisibility(View.VISIBLE);
            if(hint!=null)hint.setVisibility(View.GONE);
        }
    }
    @Override protected void onResume(){super.onResume();checkSize();}
    @Override public void onMultiWindowModeChanged(boolean multi,Configuration c){
        super.onMultiWindowModeChanged(multi,c);checkSize();
    }
    @Override public void onPictureInPictureModeChanged(boolean pip,Configuration c){
        super.onPictureInPictureModeChanged(pip,c);checkSize();
    }
}
