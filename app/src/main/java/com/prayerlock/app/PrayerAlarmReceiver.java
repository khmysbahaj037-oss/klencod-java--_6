package com.prayerlock.app;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

public class PrayerAlarmReceiver extends BroadcastReceiver {

    @Override
    public void onReceive(Context context, Intent intent) {
        SharedPreferences prefs = context.getSharedPreferences("PrayerPrefs", Context.MODE_PRIVATE);
        int durationMinutes = prefs.getInt("lock_duration", 15);

        long endTime = System.currentTimeMillis() + (durationMinutes * 60 * 1000L);
        prefs.edit()
                .putLong("lock_end_time", endTime)
                .putBoolean("play_athan_now", true)
                .apply();

        Intent lockIntent = new Intent(context, MainActivity.class);
        lockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        context.startActivity(lockIntent);
    }
}