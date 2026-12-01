package tn.zai.oopos.smartorder;

import android.os.Bundle;

import com.getcapacitor.BridgeActivity;

public class MainActivity extends BridgeActivity {
    @Override
    public void onCreate(Bundle savedInstanceState) {
        registerPlugin(NetPrintPlugin.class);
        super.onCreate(savedInstanceState);
    }
}
