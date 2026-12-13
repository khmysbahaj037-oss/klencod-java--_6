package com.prayerlock.app;

import android.accessibilityservice.AccessibilityService;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.view.accessibility.AccessibilityEvent;
import java.util.HashSet;
import java.util.Set;

public class AppLockService extends AccessibilityService {

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        if (event.getEventType() == AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED && event.getPackageName() != null) {
            String openedPackage = event.getPackageName().toString();
            SharedPreferences prefs = getSharedPreferences("PrayerPrefs", Context.MODE_PRIVATE);

            long lockEndTime = prefs.getLong("lock_end_time", 0);
            boolean isLockedNow = System.currentTimeMillis() < lockEndTime;

            if (isLockedNow && !openedPackage.equals(getPackageName())) {
                Set<String> lockedApps = prefs.getStringSet("locked_apps", new HashSet<>());
                if (lockedApps.contains(openedPackage)) {
                    Intent lockIntent = new Intent(this, MainActivity.class);
                    lockIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                    startActivity(lockIntent);
                }
            }
        }
    }

    @Override
    public void onInterrupt() {}
}