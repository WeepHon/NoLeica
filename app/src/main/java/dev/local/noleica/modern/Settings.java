package dev.local.noleica.modern;
import android.app.*;
import android.os.Bundle;
import android.content.SharedPreferences;
import android.widget.*;
import io.github.libxposed.service.*;

public class Settings extends Activity {
    static volatile XposedService service;
    static java.lang.ref.WeakReference<Settings> active = new java.lang.ref.WeakReference<>(null);
    static {
        XposedServiceHelper.registerListener(new XposedServiceHelper.OnServiceListener(){
            public void onServiceBind(XposedService s){ update(s); }
            public void onServiceDied(XposedService s){ if(service==s) update(null); }
            void update(XposedService s){ service=s; new android.os.Handler(android.os.Looper.getMainLooper()).post(()->{ Settings a=active.get(); if(a!=null) a.render(); }); }
        });
    }
    LinearLayout panel;
    SharedPreferences prefs;
    int teal=0xff006557,ink=0xff152b29,muted=0xff495e5b;
    int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    TextView text(String s,int size,int color,int top){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);t.setPadding(0,dp(top),0,dp(5));t.setLineSpacing(dp(2),1);panel.addView(t);return t;
    }
    void toggle(String title,String key){
        Switch v=new Switch(this);v.setText(title);v.setTextSize(17);v.setTextColor(ink);v.setMinHeight(dp(56));v.setChecked(prefs.getBoolean(key,false));panel.addView(v);
        v.setOnCheckedChangeListener((b,on)->save(prefs.edit().putBoolean(key,on)));
    }
    void save(SharedPreferences.Editor e){
        try {if(e.commit()){Toast.makeText(this,"已保存，请强停并重新打开相机",Toast.LENGTH_SHORT).show();return;}}catch(RuntimeException ignored){}
        Toast.makeText(this,"保存失败，请检查 LSPosed 连接",Toast.LENGTH_LONG).show();render();
    }
    public void onCreate(Bundle b){super.onCreate(b);getWindow().setStatusBarColor(teal);}
    protected void onResume(){super.onResume();active=new java.lang.ref.WeakReference<>(this);render();}
    protected void onPause(){active.clear();super.onPause();}
    void render(){
        ScrollView scroll=new ScrollView(this);scroll.setBackgroundColor(0xfff6f8f5);panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);panel.setPadding(dp(24),dp(20),dp(24),dp(40));scroll.addView(panel);setContentView(scroll);
        text("NoLeica   /   2.4",14,teal,8);text("相机调校",30,ink,6);
        try {prefs=service==null?null:service.getRemotePreferences("camera");}catch(RuntimeException ex){prefs=null;}
        if(prefs==null){text("等待 LSPosed 连接",19,teal,28);text("请在支持 API 102 的框架中启用 NoLeica，勾选系统相机，再重新打开此页。连接前不会写入设置。",16,muted,8);return;}
        text("框架已连接。调整后请强行停止系统相机，再重新打开。",15,muted,4);
        text("色彩与光照",15,teal,24);toggle("去除徕卡暗角","shade");
        int value=prefs.getInt("lut",0);TextView label=text("CV 色调减弱   "+value+"%",17,ink,10);
        SeekBar bar=new SeekBar(this);bar.setMax(100);bar.setProgress(value);bar.setMinHeight(dp(48));bar.setContentDescription("CV 色调减弱百分比");panel.addView(bar);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener(){boolean moving;
            public void onStartTrackingTouch(SeekBar s){moving=true;}
            public void onStopTrackingTouch(SeekBar s){moving=false;save(prefs.edit().putInt("lut",s.getProgress()));}
            public void onProgressChanged(SeekBar s,int i,boolean user){label.setText("CV 色调减弱   "+i+"%");if(user&&!moving)save(prefs.edit().putInt("lut",i));}
        });
        text("0% 保留原色调，100% 跳过这层 LUT。",14,muted,0);
        toggle("单独跳过场景 LUT","scenes");
        text("美食、人像、夜景、植物、日出日落减弱至零，通用 LUT 仍按滑杆设置。",14,muted,0);
        text("徕卡风格请求  ·  实验功能",15,teal,24);
        toggle("跳过经典风格请求","classic");toggle("跳过生动风格请求","vivid");
        text("仅跳过相机会话里的风格参数。系统可能回退到默认风格，不影响上方的 LUT 设置。",14,muted,0);
        text("场景与人像  ·  实验功能",15,teal,24);
        toggle("请求关闭 AI 画质增强","ai");toggle("肤色调整强度归零","skin");toggle("磨皮强度归零","smooth");
        text("仅调整相机实际下发的对应参数，包括手动美颜。不会主动关闭 HDR 或人脸检测。",14,muted,0);
        text("细节处理  ·  实验功能",15,teal,26);toggle("请求关闭锐化","edge");toggle("请求关闭降噪","noise");
        text("作用于 Camera2 预览和拍摄请求。设备可能忽略设置或出现噪点、拍摄异常，建议一次只试一项。",14,muted,0);
        text("成片诊断",15,teal,24);toggle("记录处理节点","trace");
        text("在 LSPosed 日志中搜索 NoLeica，查看 CvType、请求前后值和成片返回参数。不会记录照片或路径。",14,muted,4);
        Button reset=new Button(this);reset.setText("恢复全部原厂设置");reset.setTextColor(teal);panel.addView(reset);reset.setOnClickListener(v->new AlertDialog.Builder(this).setMessage("关闭所有模块调整？不会清除相机数据。").setNegativeButton("取消",null).setPositiveButton("恢复",(d,i)->{save(prefs.edit().clear());render();}).show());
    }
}
