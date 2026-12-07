package com.worldwatch.app;

import android.content.Intent;
import android.webkit.WebView;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "BroadcastViewer")
public class BroadcastViewerPlugin extends Plugin {
    @PluginMethod
    public void open(PluginCall call) {
        String url = call.getString("url", "");
        if (url == null || !(url.startsWith("https://"))) {
            call.reject("Only secure HTTPS broadcast pages are supported");
            return;
        }
        Intent intent = new Intent(getContext(), BroadcastViewerActivity.class);
        intent.putExtra("broadcast_url", url);
        getActivity().runOnUiThread(() -> {
            getActivity().startActivity(intent);
            JSObject result = new JSObject();
            result.put("opened", true);
            call.resolve(result);
        });
    }
}
