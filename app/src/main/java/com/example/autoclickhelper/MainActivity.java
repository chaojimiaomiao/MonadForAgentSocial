package com.example.autoclickhelper;

import android.annotation.SuppressLint;
import android.app.AlarmManager;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.autoclickhelper.bili.BiliPublisher;
import com.example.autoclickhelper.xhs.XhsPublisher;

import java.util.Calendar;

public class MainActivity extends AppCompatActivity {

    private AiDailyService aiDailyService;
    private TextView serviceStatus;
    private View serviceStatusDot;
    private Button btnToggleService;
    private Button btnExecuteTask;
    private TextView taskTime;
    private SharedPreferences prefs;
    private boolean isServiceRunning = false;
    //https://www.coze.cn/s/wV2QV_B7DIA/
    public static String mySummary = "https://aka.doubaocdn.com/s/MZ6jvrbTc8";
    // "";//我的梦核日报
    //原来coze的链接是 https://www.coze.cn/s/jkXlqjjW2D8/
    public static String myDailyPic = "https://aka.doubaocdn.com/s/TqVDF4iCWP";
    public String rundownPic = "https://www.coze.cn/s/xGp23YQrXk8/";// 9FpFr21m6RM，YU0mVZZLdr4
            //"https://www.coze.cn/s/YU0mVZZLdr4/";//这个链接似乎每个月过期一回
        //"https://jv4596c5br.coze.site/";//短链不更新：https://www.coze.cn/s/B10zAJt228c/


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        prefs = getSharedPreferences("AutoClickHelper", Context.MODE_PRIVATE);

        serviceStatus = findViewById(R.id.service_status);
        serviceStatusDot = findViewById(R.id.service_status_dot);
        btnToggleService = findViewById(R.id.btn_toggle_service);
        btnExecuteTask = findViewById(R.id.btn_execute_task);//此处是发布贴图号
        taskTime = findViewById(R.id.task_time);

        Button btnSetTime = findViewById(R.id.btn_set_time);
        Button btnSettings = findViewById(R.id.btn_settings);

        String time = prefs.getString("task_time", "08:00");
        taskTime.setText(time);

        btnToggleService.setOnClickListener(v -> toggleService());
        btnExecuteTask.setOnClickListener(v -> executeTask(1));
        btnSetTime.setOnClickListener(v -> showTimePicker());
        btnSettings.setOnClickListener(v -> openSettings());
        //此处是发企业公众号
        findViewById(R.id.btn_execute_task1).setOnClickListener(v -> executeTask(5));

        aiDailyService = new AiDailyService();
        generateDownloadPic();
        downloadRundownPic();
        downloadBiliPic();
        findViewById(R.id.btn_execute_task4).setOnClickListener(v -> runBiliTask());
        findViewById(R.id.btn_execute_task5).setOnClickListener(v -> runXhsTask());
    }

    private void runXhsTask() {
        if (!AutoClickerAccessibilityService.isRunning()) {
            Toast.makeText(this, "请先开启无障碍权限", Toast.LENGTH_SHORT).show();
            return;
        }
        new XhsPublisher(AutoClickerAccessibilityService.getInstance()).start();
        Toast.makeText(this, "小红书发布已开始", Toast.LENGTH_SHORT).show();
    }

    private void runBiliTask() {
        if (!AutoClickerAccessibilityService.isRunning()) {
            Toast.makeText(this, "请先开启无障碍权限", Toast.LENGTH_SHORT).show();
            return;
        }
        new BiliPublisher(AutoClickerAccessibilityService.getInstance()).start();
        Toast.makeText(this, "B站发布已开始", Toast.LENGTH_SHORT).show();
    }

    private void downloadRundownPic() {//5张贴图号
        findViewById(R.id.btn_download_rundownAI).setOnClickListener(v -> {
            aiDailyService.downloadPicAndTxt(this, rundownPic, new
                    AiDailyService.OnCompleteListener() {
                        @Override
                        public void onSuccess(String savedPath, Bitmap bitmap) {
                            Toast.makeText(MainActivity.this, "日报已保存: " + savedPath, Toast.LENGTH_SHORT).show();
                        }
                        @Override
                        public void onError(String error) {
                            Toast.makeText(MainActivity.this, "失败: " + error, Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    private void downloadBiliPic() {//B站图文下载，与企业公众号一致：下载5图 + 存 rundown_title
        findViewById(R.id.btn_generate_download4).setOnClickListener(v -> {
            aiDailyService.downloadPicAndTxt(this, rundownPic, new
                    AiDailyService.OnCompleteListener() {
                        @Override
                        public void onSuccess(String savedPath, Bitmap bitmap) {
                            Toast.makeText(MainActivity.this, "日报已保存: " + savedPath, Toast.LENGTH_SHORT).show();
                        }
                        @Override
                        public void onError(String error) {
                            Toast.makeText(MainActivity.this, "失败: " + error, Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    private void generateDownloadPic() {//单张贴图号
        findViewById(R.id.btn_generate_download).setOnClickListener(v -> {
            aiDailyService.downloadPicAndTxt(this, mySummary, new
                    AiDailyService.OnCompleteListener() {
                        @Override
                        public void onSuccess(String savedPath, Bitmap bitmap) {
                            Toast.makeText(MainActivity.this, "日报已保存: " + savedPath, Toast.LENGTH_SHORT).show();
                        }
                        @Override
                        public void onError(String error) {
                            Toast.makeText(MainActivity.this, "失败: " + error, Toast.LENGTH_SHORT).show();
                        }
                    });
        });
        findViewById(R.id.btn_generate_download2).setOnClickListener(v -> {//个人贴图号下载链接 mySummary，改这就行，就是一张图的逻辑
            aiDailyService.downloadPicAndTxt(this, mySummary, new
                    AiDailyService.OnCompleteListener() {
                        @Override
                        public void onSuccess(String savedPath, Bitmap bitmap) {
                            Toast.makeText(MainActivity.this, "日报已保存: " + savedPath, Toast.LENGTH_SHORT).show();
                        }
                        @Override
                        public void onError(String error) {
                            Toast.makeText(MainActivity.this, "失败: " + error, Toast.LENGTH_SHORT).show();
                        }
                    });
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateServiceStatus();
    }

    protected void onDestroy() {
        super.onDestroy();
        if (aiDailyService != null) {
            aiDailyService.shutdown();
        }
    }

    private void updateServiceStatus() {
        isServiceRunning = AutoClickerService.isRunning();
        if (isServiceRunning) {
            serviceStatus.setText(R.string.status_running);
            serviceStatusDot.setBackgroundResource(R.drawable.dot_success);
            btnToggleService.setText(R.string.btn_stop_service);
        } else {
            serviceStatus.setText(R.string.status_stopped);
            serviceStatusDot.setBackgroundResource(R.drawable.dot_pending);
            btnToggleService.setText(R.string.btn_start_service);
        }
    }

    private void toggleService() {
        if (isServiceRunning) {
            stopService(new Intent(this, AutoClickerService.class));
            cancelAlarm();
        } else {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                startForegroundService(new Intent(this, AutoClickerService.class));
            }
            scheduleAlarm();
        }
        updateServiceStatus();
    }

    private void executeTask(int imgCount) {
        if (!AutoClickerAccessibilityService.isRunning()) {
            Toast.makeText(this, "请先开启无障碍权限", Toast.LENGTH_SHORT).show();
            return;
        }

        Intent intent = new Intent(this, AutoClickerService.class);
        intent.putExtra("action", "execute_task");
        intent.putExtra("img_count", imgCount);
        startService(intent);

        Toast.makeText(this, "开始执行任务", Toast.LENGTH_SHORT).show();
    }

    private void showTimePicker() {
        String time = prefs.getString("task_time", "08:00");
        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        TimePickerDialog dialog = new TimePickerDialog(this, (view, h, m) -> {
            String newTime = String.format("%02d:%02d", h, m);
            taskTime.setText(newTime);
            prefs.edit().putString("task_time", newTime).apply();
            if (isServiceRunning) {
                scheduleAlarm();
            }
        }, hour, minute, true);

        dialog.setTitle(R.string.time_picker_title);
        dialog.show();
    }

    @SuppressLint("ScheduleExactAlarm")
    private void scheduleAlarm() {
        String time = prefs.getString("task_time", "08:00");
        String[] parts = time.split(":");
        int hour = Integer.parseInt(parts[0]);
        int minute = Integer.parseInt(parts[1]);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hour);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AutoClickerService.class);
        intent.putExtra("action", "execute_task");
        intent.putExtra("source", "alarm");  // 新增：标记来源是定时任务

        PendingIntent pendingIntent = PendingIntent.getService(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        /*if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        } else {
            alarmManager.setExact(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), pendingIntent);
        }*/
        alarmManager.setRepeating(AlarmManager.RTC_WAKEUP, calendar.getTimeInMillis(), AlarmManager.INTERVAL_DAY, pendingIntent);
    }

    private void cancelAlarm() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, AutoClickerService.class);
        PendingIntent pendingIntent = PendingIntent.getService(this, 0, intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);
        alarmManager.cancel(pendingIntent);
    }

    private void openSettings() {
        prefs.edit().putBoolean("guide_completed", false).apply();
        Intent intent = new Intent(this, GuideActivity.class);
        startActivity(intent);
        finish();
    }
}