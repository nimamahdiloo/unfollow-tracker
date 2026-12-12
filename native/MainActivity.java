package com.nima.unfollowtracker;

import android.os.Bundle;
import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(InstagramLoginPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
