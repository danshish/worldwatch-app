package com.worldwatch.app;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.work.Constraints;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.NetworkType;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import java.util.concurrent.TimeUnit;
import java.util.HashSet;
import java.util.Set;
import org.json.JSONArray;

@CapacitorPlugin(name = "BackgroundAlerts")
public class BackgroundAlertsPlugin extends Plugin {
  @PluginMethod
  public void getAlertHistory(PluginCall call) {
    SharedPreferences prefs = getContext().getSharedPreferences("worldwatch-alerts", Context.MODE_PRIVATE);
    JSObject result = new JSObject();
    result.put("history", prefs.getString("alert-history", "[]"));
    call.resolve(result);
  }

  @PluginMethod
  public void recordAlert(PluginCall call) {
    String title = call.getString("title", "WORLDWATCH alert");
    String body = call.getString("body", "");
    SharedPreferences prefs = getContext().getSharedPreferences("worldwatch-alerts", Context.MODE_PRIVATE);
    try {
      JSONArray previous = new JSONArray(prefs.getString("alert-history", "[]"));
      JSONArray next = new JSONArray();
      org.json.JSONObject item = new org.json.JSONObject();
      item.put("title", title); item.put("body", body);
      item.put("time", new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm", java.util.Locale.getDefault()).format(new java.util.Date()));
      next.put(item);
      for (int i = 0; i < previous.length() && i < 29; i++) next.put(previous.getJSONObject(i));
      prefs.edit().putString("alert-history", next.toString()).apply();
      call.resolve();
    } catch (Exception e) {
      call.reject("Could not record alert", e);
    }
  }

  @PluginMethod
  public void configureAlerts(PluginCall call) {
    boolean news = call.getBoolean("news", false);
    boolean videos = call.getBoolean("videos", false);
    boolean nuclear = call.getBoolean("nuclear", false);
    Context context = getContext();
    SharedPreferences prefs = context.getSharedPreferences("worldwatch-alerts", Context.MODE_PRIVATE);
    JSONArray selected = call.getData().optJSONArray("countries");
    Set<String> followed = new HashSet<>();
    if (selected != null) {
      for (int i = 0; i < selected.length(); i++) {
        String country = selected.optString(i, "");
        if (!country.isEmpty()) followed.add(country);
      }
    }
    prefs.edit().putBoolean("news", news).putBoolean("videos", videos).putBoolean("nuclear", nuclear).putStringSet("followed-countries", followed).apply();
    WorkManager manager = WorkManager.getInstance(context);
    if (!news && !videos && !nuclear) {
      manager.cancelUniqueWork("worldwatch-background-alerts");
    } else {
      Constraints constraints = new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
      PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(WorldWatchAlertsWorker.class, 15, TimeUnit.MINUTES)
        .setConstraints(constraints).build();
      manager.enqueueUniquePeriodicWork("worldwatch-background-alerts", ExistingPeriodicWorkPolicy.UPDATE, request);
    }
    call.resolve();
  }
}