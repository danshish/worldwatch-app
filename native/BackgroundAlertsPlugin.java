package com.worldwatch.app;
import android.content.Context;
import android.content.SharedPreferences;
import androidx.work.*;
import com.getcapacitor.*;
import com.getcapacitor.annotation.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import org.json.JSONArray;

@CapacitorPlugin(name = "BackgroundAlerts")
public class BackgroundAlertsPlugin extends Plugin {
  private static final String UNIQUE_WORK = "worldwatch-background-alerts";
  @PluginMethod public void getAlertHistory(PluginCall call) {
    SharedPreferences p=getContext().getSharedPreferences("worldwatch-alerts",Context.MODE_PRIVATE);
    JSObject r=new JSObject(); r.put("history",p.getString("alert-history","[]")); call.resolve(r);
  }
  @PluginMethod public void getAlertDiagnostics(PluginCall call) {
    Context c=getContext(); SharedPreferences p=c.getSharedPreferences("worldwatch-alerts",Context.MODE_PRIVATE);
    JSObject r=new JSObject();
    r.put("news",p.getBoolean("news",false)); r.put("videos",p.getBoolean("videos",false)); r.put("nuclear",p.getBoolean("nuclear",false));
    r.put("configuredAt",p.getLong("configured-at",0L)); r.put("lastRunStarted",p.getLong("last-run-started",0L));
    r.put("lastRunFinished",p.getLong("last-run-finished",0L)); r.put("lastRunResult",p.getString("last-run-result","NEVER_RUN"));
    r.put("lastRunError",p.getString("last-run-error","")); r.put("runCount",p.getInt("run-count",0)); r.put("periodMinutes",15);
    try {
      List<WorkInfo> infos=WorkManager.getInstance(c).getWorkInfosForUniqueWork(UNIQUE_WORK).get(5,TimeUnit.SECONDS);
      if(infos==null||infos.isEmpty()){r.put("workState","MISSING");r.put("workExists",false);}
      else {WorkInfo w=infos.get(0);r.put("workState",w.getState().name());r.put("workExists",true);r.put("workId",w.getId().toString());r.put("runAttemptCount",w.getRunAttemptCount());}
      call.resolve(r);
    } catch(Exception e) {r.put("workState","DIAGNOSTIC_ERROR");r.put("workExists",false);r.put("diagnosticError",e.getMessage()==null?e.getClass().getSimpleName():e.getMessage());call.resolve(r);}
  }
  @PluginMethod public void recordAlert(PluginCall call) {
    String title=call.getString("title","WORLDWATCH alert"),body=call.getString("body","");
    SharedPreferences p=getContext().getSharedPreferences("worldwatch-alerts",Context.MODE_PRIVATE);
    try {JSONArray old=new JSONArray(p.getString("alert-history","[]")),next=new JSONArray();org.json.JSONObject item=new org.json.JSONObject();
      item.put("title",title);item.put("body",body);item.put("time",new java.text.SimpleDateFormat("yyyy-MM-dd HH:mm",java.util.Locale.getDefault()).format(new java.util.Date()));
      next.put(item);for(int i=0;i<old.length()&&i<29;i++)next.put(old.getJSONObject(i));p.edit().putString("alert-history",next.toString()).apply();call.resolve();
    } catch(Exception e){call.reject("Could not record alert",e);}
  }
  @PluginMethod public void configureAlerts(PluginCall call) {
    boolean news=call.getBoolean("news",false),videos=call.getBoolean("videos",false),nuclear=call.getBoolean("nuclear",false);
    Context c=getContext();SharedPreferences p=c.getSharedPreferences("worldwatch-alerts",Context.MODE_PRIVATE);
    JSONArray selected=call.getData().optJSONArray("countries");Set<String> followed=new HashSet<>();
    if(selected!=null)for(int i=0;i<selected.length();i++){String id=selected.optString(i,"");if(!id.isEmpty())followed.add(id);}
    p.edit().putBoolean("news",news).putBoolean("videos",videos).putBoolean("nuclear",nuclear).putStringSet("followed-countries",followed).putLong("configured-at",System.currentTimeMillis()).apply();
    WorkManager manager=WorkManager.getInstance(c);
    if(!news&&!videos&&!nuclear)manager.cancelUniqueWork(UNIQUE_WORK);
    else {Constraints constraints=new Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build();
      PeriodicWorkRequest request=new PeriodicWorkRequest.Builder(WorldWatchAlertsWorker.class,15,TimeUnit.MINUTES).setConstraints(constraints).build();
      manager.enqueueUniquePeriodicWork(UNIQUE_WORK,ExistingPeriodicWorkPolicy.UPDATE,request);}
    call.resolve();
  }
}