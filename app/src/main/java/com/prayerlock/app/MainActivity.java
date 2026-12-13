package com.prayerlock.app;

import android.app.Activity;
import android.app.AlarmManager;
import android.app.AlertDialog;
import android.app.PendingIntent;
import android.app.TimePickerDialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.ApplicationInfo;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.media.AudioAttributes;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.media.Ringtone;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class MainActivity extends Activity {

    private SharedPreferences prefs;
    private TextView timerText;
    private TextView quranView;
    private Button startLockBtn;
    private Button stopAthanBtn;
    private CountDownTimer activeTimer;
    private MediaPlayer athanPlayer;
    private Ringtone fallbackRingtone;

    private final int COLOR_BG_DARK = Color.parseColor("#081C18");
    private final int COLOR_CARD = Color.parseColor("#10322B");
    private final int COLOR_GOLD = Color.parseColor("#D4AF37");
    private final int COLOR_GOLD_LIGHT = Color.parseColor("#F3E5AB");
    private final int COLOR_TEXT_WHITE = Color.parseColor("#F5F5F0");

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = getSharedPreferences("PrayerPrefs", Context.MODE_PRIVATE);

        ScrollView scrollView = new ScrollView(this);
        scrollView.setBackgroundColor(COLOR_BG_DARK);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(45, 50, 45, 50);
        scrollView.addView(layout);

        TextView bismillahHeader = new TextView(this);
        bismillahHeader.setText("۞  تَطْبِيقُ صَلَاتِي  ۞");
        bismillahHeader.setTextSize(24f);
        bismillahHeader.setTextColor(COLOR_GOLD);
        bismillahHeader.setTypeface(null, Typeface.BOLD);
        bismillahHeader.setGravity(Gravity.CENTER);
        layout.addView(bismillahHeader);

        TextView subTitle = new TextView(this);
        subTitle.setText("خُشوعٌ في الصَّلاةِ، وَرَاحَةٌ مَعَ القُرآن");
        subTitle.setTextSize(14f);
        subTitle.setTextColor(COLOR_GOLD_LIGHT);
        subTitle.setGravity(Gravity.CENTER);
        subTitle.setPadding(0, 8, 0, 35);
        layout.addView(subTitle);

        LinearLayout setupCard = createCardLayout();
        setupCard.addView(createSectionTitle("✦ الصلاحيات الضرورية (فعّلها جميعاً)"));

        Button overlayBtn = createStyledButton("1. إذن الظهور فوق التطبيقات", COLOR_CARD, COLOR_GOLD_LIGHT);
        overlayBtn.setOnClickListener(v -> {
            if (!Settings.canDrawOverlays(this)) {
                Intent intent = new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + getPackageName()));
                startActivity(intent);
            } else {
                Toast.makeText(this, "مفعل بالفعل ✓", Toast.LENGTH_SHORT).show();
            }
        });
        setupCard.addView(overlayBtn);

        Button alarmPermBtn = createStyledButton("2. إذن منبه الأذان الدقيق (مهم جداً)", COLOR_CARD, COLOR_GOLD_LIGHT);
        alarmPermBtn.setOnClickListener(v -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                AlarmManager am = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
                if (am != null && !am.canScheduleExactAlarms()) {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                            Uri.parse("package:" + getPackageName()));
                    startActivity(intent);
                } else {
                    Toast.makeText(this, "إذن المنبه مفعل بالفعل ✓", Toast.LENGTH_SHORT).show();
                }
            } else {
                Toast.makeText(this, "مفعل تلقائياً على جهازك ✓", Toast.LENGTH_SHORT).show();
            }
        });
        setupCard.addView(alarmPermBtn);

        Button accessBtn = createStyledButton("3. خدمة قفل التطبيقات (Accessibility)", COLOR_CARD, COLOR_GOLD_LIGHT);
        accessBtn.setOnClickListener(v -> {
            Intent intent = new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS);
            startActivity(intent);
            Toast.makeText(this, "اختر صلاتي أو PrayerLock وقم بتفعيله", Toast.LENGTH_LONG).show();
        });
        setupCard.addView(accessBtn);

        Button selectAppsBtn = createStyledButton("4. تحديد التطبيقات المراد قفلها (بالأيقونات)", Color.parseColor("#184A40"), COLOR_GOLD);
        selectAppsBtn.setOnClickListener(v -> showAppSelectionDialog());
        setupCard.addView(selectAppsBtn);
        layout.addView(setupCard);

        LinearLayout prayersCard = createCardLayout();
        prayersCard.addView(createSectionTitle("🕌 مواقيت الصلوات الخمس (صباحاً / مساءً)"));

        String[] prayers = {"الفجر", "الظهر", "العصر", "المغرب", "العشاء"};
        for (int i = 0; i < prayers.length; i++) {
            final int prayerIndex = i;
            final String prayerName = prayers[i];
            String savedTime = prefs.getString(prayerName, "غير محدد");
            Button prayerBtn = createStyledButton("صلاة " + prayerName + "   |   " + savedTime, COLOR_BG_DARK, COLOR_TEXT_WHITE);
            prayerBtn.setOnClickListener(v -> showTimePicker(prayerName, prayerIndex, prayerBtn));
            prayersCard.addView(prayerBtn);
        }
        layout.addView(prayersCard);

        LinearLayout controlCard = createCardLayout();
        controlCard.addView(createSectionTitle("⏳ مدة الخلوة والصلاة"));

        int savedDuration = prefs.getInt("lock_duration", 15);
        RadioGroup radioGroup = new RadioGroup(this);
        radioGroup.setOrientation(RadioGroup.HORIZONTAL);
        radioGroup.setGravity(Gravity.CENTER);
        radioGroup.setPadding(0, 10, 0, 20);

        int[] options = {10, 15, 20};
        for (int mins : options) {
            RadioButton rb = new RadioButton(this);
            rb.setText(mins + " دقيقة  ");
            rb.setTextColor(COLOR_GOLD_LIGHT);
            rb.setTextSize(15f);
            rb.setId(mins);
            if (mins == savedDuration) rb.setChecked(true);
            radioGroup.addView(rb);
        }
        radioGroup.setOnCheckedChangeListener((group, checkedId) ->
                prefs.edit().putInt("lock_duration", checkedId).apply());
        controlCard.addView(radioGroup);

        startLockBtn = createStyledButton("بدء وضع الصلاة والقرآن الآن", COLOR_GOLD, COLOR_BG_DARK);
        startLockBtn.setTypeface(null, Typeface.BOLD);
        startLockBtn.setOnClickListener(v -> {
            int mins = prefs.getInt("lock_duration", 15);
            long endTime = System.currentTimeMillis() + (mins * 60 * 1000L);
            prefs.edit().putLong("lock_end_time", endTime).apply();
            checkAndStartLockUI();
        });
        controlCard.addView(startLockBtn);

        stopAthanBtn = createStyledButton("🔊 تجربة صوت الأذان / إيقاف", Color.parseColor("#5C1D1D"), COLOR_TEXT_WHITE);
        stopAthanBtn.setOnClickListener(v -> {
            if ((athanPlayer != null && athanPlayer.isPlaying()) || (fallbackRingtone != null && fallbackRingtone.isPlaying())) {
                stopAllSounds();
                Toast.makeText(this, "تم إيقاف الصوت", Toast.LENGTH_SHORT).show();
            } else {
                playAthanSound();
            }
        });
        controlCard.addView(stopAthanBtn);

        layout.addView(controlCard);

        timerText = new TextView(this);
        timerText.setTextSize(19f);
        timerText.setTextColor(COLOR_GOLD);
        timerText.setTypeface(null, Typeface.BOLD);
        timerText.setGravity(Gravity.CENTER);
        timerText.setPadding(0, 20, 0, 15);
        layout.addView(timerText);

        quranView = new TextView(this);
        quranView.setTextSize(20f);
        quranView.setTextColor(COLOR_TEXT_WHITE);
        quranView.setLineSpacing(15f, 1.2f);
        quranView.setGravity(Gravity.CENTER);
        quranView.setPadding(35, 35, 35, 35);
        layout.addView(quranView);

        setContentView(scrollView);
    }

    private LinearLayout createCardLayout() {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(30, 30, 30, 30);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 30);
        card.setLayoutParams(params);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(COLOR_CARD);
        shape.setCornerRadius(32f);
        shape.setStroke(2, Color.parseColor("#3D6B5E"));
        card.setBackground(shape);
        return card;
    }

    private TextView createSectionTitle(String text) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(16f);
        tv.setTextColor(COLOR_GOLD);
        tv.setTypeface(null, Typeface.BOLD);
        tv.setPadding(0, 0, 0, 20);
        return tv;
    }

    private Button createStyledButton(String text, int bgColor, int textColor) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextColor(textColor);
        btn.setTextSize(15f);
        btn.setAllCaps(false);

        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.setMargins(0, 0, 0, 16);
        btn.setLayoutParams(params);

        GradientDrawable shape = new GradientDrawable();
        shape.setColor(bgColor);
        shape.setCornerRadius(24f);
        shape.setStroke(2, COLOR_GOLD);
        btn.setBackground(shape);
        return btn;
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (prefs.getBoolean("play_athan_now", false)) {
            prefs.edit().putBoolean("play_athan_now", false).apply();
            playAthanSound();
        }
        checkAndStartLockUI();
    }

    @Override
    protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if (prefs.getBoolean("play_athan_now", false)) {
            prefs.edit().putBoolean("play_athan_now", false).apply();
            playAthanSound();
        }
        checkAndStartLockUI();
    }

    private void playAthanSound() {
        stopAllSounds();
        try {
            AudioManager am = (AudioManager) getSystemService(Context.AUDIO_SERVICE);
            if (am != null) {
                am.setStreamVolume(AudioManager.STREAM_ALARM,
                        am.getStreamMaxVolume(AudioManager.STREAM_ALARM), 0);
            }
            athanPlayer = new MediaPlayer();
            athanPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build());
            Uri athanUri = Uri.parse("android.resource://" + getPackageName() + "/" + R.raw.athan);
            athanPlayer.setDataSource(this, athanUri);
            athanPlayer.prepare();
            athanPlayer.start();
            Toast.makeText(this, "يصدح الأذان الآن 🕌", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Uri alarmUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            fallbackRingtone = RingtoneManager.getRingtone(this, alarmUri);
            if (fallbackRingtone != null) fallbackRingtone.play();
            Toast.makeText(this, "تم تشغيل منبه النظام", Toast.LENGTH_SHORT).show();
        }
    }

    private void stopAllSounds() {
        try {
            if (athanPlayer != null) {
                if (athanPlayer.isPlaying()) athanPlayer.stop();
                athanPlayer.release();
                athanPlayer = null;
            }
            if (fallbackRingtone != null && fallbackRingtone.isPlaying()) {
                fallbackRingtone.stop();
            }
        } catch (Exception ignored) {}
    }

    private void showAppSelectionDialog() {
        PackageManager pm = getPackageManager();
        List allPackages = pm.getInstalledApplications(PackageManager.GET_META_DATA);

        Collections.sort(allPackages, (a, b) -> {
            ApplicationInfo appA = (ApplicationInfo) a;
            ApplicationInfo appB = (ApplicationInfo) b;
            return pm.getApplicationLabel(appA).toString()
                    .compareToIgnoreCase(pm.getApplicationLabel(appB).toString());
        });

        ArrayList tempNames = new ArrayList();
        ArrayList tempPkgs = new ArrayList();
        ArrayList tempIcons = new ArrayList();

        for (int i = 0; i < allPackages.size(); i++) {
            ApplicationInfo appInfo = (ApplicationInfo) allPackages.get(i);
            if (pm.getLaunchIntentForPackage(appInfo.packageName) != null
                    && !appInfo.packageName.equals(getPackageName())) {
                tempNames.add(pm.getApplicationLabel(appInfo).toString());
                tempPkgs.add(appInfo.packageName);
                tempIcons.add(pm.getApplicationIcon(appInfo));
            }
        }

        final String[] appNames = (String[]) tempNames.toArray(new String[0]);
        final String[] packageNames = (String[]) tempPkgs.toArray(new String[0]);
        final Drawable[] appIcons = (Drawable[]) tempIcons.toArray(new Drawable[0]);

        final Set savedLockedApps = new HashSet(prefs.getStringSet("locked_apps", new HashSet()));

        ListView listView = new ListView(this);
        listView.setChoiceMode(ListView.CHOICE_MODE_MULTIPLE);
        listView.setPadding(20, 10, 20, 10);

        BaseAdapter adapter = new BaseAdapter() {
            @Override
            public int getCount() { return appNames.length; }

            @Override
            public Object getItem(int position) { return appNames[position]; }

            @Override
            public long getItemId(int position) { return position; }

            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                LinearLayout row = new LinearLayout(MainActivity.this);
                row.setOrientation(LinearLayout.HORIZONTAL);
                row.setGravity(Gravity.CENTER_VERTICAL);
                row.setPadding(25, 20, 25, 20);

                CheckBox checkBox = new CheckBox(MainActivity.this);
                checkBox.setChecked(savedLockedApps.contains(packageNames[position]));
                checkBox.setFocusable(false);
                checkBox.setClickable(false);

                ImageView iconView = new ImageView(MainActivity.this);
                iconView.setImageDrawable(appIcons[position]);
                LinearLayout.LayoutParams iconParams = new LinearLayout.LayoutParams(95, 95);
                iconParams.setMargins(25, 0, 25, 0);
                iconView.setLayoutParams(iconParams);

                TextView nameView = new TextView(MainActivity.this);
                nameView.setText(appNames[position]);
                nameView.setTextSize(16f);
                nameView.setTextColor(Color.WHITE);

                row.addView(checkBox);
                row.addView(iconView);
                row.addView(nameView);
                return row;
            }
        };

        listView.setAdapter(adapter);
        listView.setOnItemClickListener((parent, view, position, id) -> {
            String pkg = packageNames[position];
            if (savedLockedApps.contains(pkg)) {
                savedLockedApps.remove(pkg);
            } else {
                savedLockedApps.add(pkg);
            }
            adapter.notifyDataSetChanged();
        });

        new AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
                .setTitle("اختر التطبيقات المراد قفلها")
                .setView(listView)
                .setPositiveButton("حفظ الاختيارات", (dialog, which) -> {
                    prefs.edit().putStringSet("locked_apps", savedLockedApps).apply();
                    Toast.makeText(this, "تم حفظ " + savedLockedApps.size() + " تطبيقات للقفل ✓", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("إلغاء", null)
                .show();
    }

    private void showTimePicker(String prayerName, int requestCode, Button btn) {
        Calendar cal = Calendar.getInstance();
        new TimePickerDialog(this, (view, hourOfDay, minute) -> {
            String amPm = (hourOfDay >= 12) ? "مساءً" : "صباحاً";
            int hour12 = hourOfDay % 12;
            if (hour12 == 0) hour12 = 12;

            String formattedTime = String.format(Locale.US, "%02d:%02d %s", hour12, minute, amPm);
            prefs.edit().putString(prayerName, formattedTime).apply();
            btn.setText("صلاة " + prayerName + "   |   " + formattedTime);
            schedulePrayerAlarm(hourOfDay, minute, requestCode);
        }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show();
    }

    private void schedulePrayerAlarm(int hourOfDay, int minute, int requestCode) {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        if (alarmManager == null) return;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !alarmManager.canScheduleExactAlarms()) {
            Toast.makeText(this, "يرجى تفعيل (إذن منبه الأذان الدقيق) أولاً!", Toast.LENGTH_LONG).show();
            Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                    Uri.parse("package:" + getPackageName()));
            startActivity(intent);
            return;
        }

        Intent intent = new Intent(this, PrayerAlarmReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this, requestCode, intent, PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Calendar calendar = Calendar.getInstance();
        calendar.set(Calendar.HOUR_OF_DAY, hourOfDay);
        calendar.set(Calendar.MINUTE, minute);
        calendar.set(Calendar.SECOND, 0);

        if (calendar.getTimeInMillis() <= System.currentTimeMillis()) {
            calendar.add(Calendar.DAY_OF_YEAR, 1);
        }

        AlarmManager.AlarmClockInfo alarmClockInfo = new AlarmManager.AlarmClockInfo(calendar.getTimeInMillis(), pendingIntent);
        alarmManager.setAlarmClock(alarmClockInfo, pendingIntent);
        Toast.makeText(this, "تم ضبط الأذان والقفل بنجاح ✓", Toast.LENGTH_SHORT).show();
    }

    private void checkAndStartLockUI() {
        long lockEndTime = prefs.getLong("lock_end_time", 0);
        long remaining = lockEndTime - System.currentTimeMillis();

        if (remaining > 0) {
                        startLockBtn.setEnabled(false);
            GradientDrawable quranFrame = new GradientDrawable();
            quranFrame.setColor(Color.parseColor("#142B22"));
            quranFrame.setCornerRadius(32f);
            quranFrame.setStroke(3, Color.parseColor("#D4AF37"));
            quranView.setBackground(quranFrame);

    
            final String prayerAdviceText = "🕌 حان وقت الصلاة 🕌\n\n" +
                    "«أَرِحْنَا بِهَا يَا بِلَالُ»\n\n" +
                    "أغلق هاتفك الآن، وتوضأ، وبادر إلى صلاة الجماعة في المسجد؛ فلقاء الله خيرٌ من كل شيء، والهاتف سيبقى مقفلاً حتى تقضي صلاتك مطمئناً.\n\n" +
                    "تَقَبَّلَ اللَّهُ طَاعَتَكُمْ 🤲";

            
            final String fullAdhkarText = "۞ بِسْمِ اللَّهِ الرَّحْمَٰنِ الرَّحِيمِ ۞\n\n" +
                    "الْحَمْدُ لِلَّهِ رَبِّ الْعَالَمِينَ (2) الرَّحْمَٰنِ الرَّحِيمِ (3) مَالِكِ يَوْمِ الدِّينِ (4) إِيَّاكَ نَعْبُدُ وَإِيَّاكَ نَسْتَعِينُ (5) اهْدِنَا الصِّرَاطَ الْمُسْتَقِيمَ (6) صِرَاطَ الَّذِينَ أَنْعَمْتَ عَلَيْهِمْ غَيْرِ الْمَغْضُوبِ عَلَيْهِمْ وَلَا الضَّالِّينَ (7)" +
                    "\n\n✦ ✦ ✦\n\n" +
                    "قَدْ أَفْلَحَ الْمُؤْمِنُونَ (1) الَّذِينَ هُمْ فِي صَلَاتِهِمْ خَاشِعُونَ (2) وَالَّذِينَ هُمْ عَنِ اللَّغْوِ مُعْرِضُونَ (3) وَالَّذِينَ هُمْ لِلزَّكَاةِ فَاعِلُونَ (4) وَالَّذِينَ هُمْ لِفُرُوجِهِمْ حَافِظُونَ (5)" +
                    "\n\n✦ ✦ ✦\n\n" +
                    "قُلْ هُوَ اللَّهُ أَحَدٌ (1) اللَّهُ الصَّمَدُ (2) لَمْ يَلِدْ وَلَمْ يُولَدْ (3) وَلَمْ يَكُن لَّهُ كُفُوًا أَحَدٌ (4)" +
                    "\n\n✦ ✦ ✦\n\n" +
                    "۞ آية الكرسي ۞\n" +
                    "اللَّهُ لَا إِلَٰهَ إِلَّا هُوَ الْحَيُّ الْقَيُّومُ ۚ لَا تَأْخُذُهُ سِنَةٌ وَلَا نَوْمٌ ۚ لَّهُ مَا فِي السَّمَاوَاتِ وَمَا فِي الْأَرْضِ ۗ مَن ذَا الَّذِي يَشْفَعُ عِندَهُ إِلَّا بِإِذْنِهِ ۚ يَعْلَمُ مَا بَيْنَ أَيْدِيهِمْ وَمَا خَلْفَهُمْ ۖ وَلَا يُحِيطُونَ بِشَيْءٍ مِّنْ عِلْمِهِ إِلَّا بِمَا شَاءَ ۚ وَسِعَ كُرْسِيُّهُ السَّمَاوَاتِ وَالْأَرْضَ ۖ وَلَا يَئُودُهُ حِفْظُهُمَا ۚ وَهُوَ الْعَلِيُّ الْعَظِيمُ (255)" +
                    "\n\n✦ ✦ ✦\n\n" +
                    "۞ أواخر سورة البقرة ۞\n" +
                    "آمَنَ الرَّسُولُ بِمَا أُنزِلَ إِلَيْهِ مِن رَّبِّهِ وَالْمُؤْمِنُونَ ۚ كُلٌّ آمَنَ بِاللَّهِ وَمَلَائِكَتِهِ وَكُتُبِهِ وَرُسُلِهِ لَا نُفَرِّقُ بَيْنَ أَحَدٍ مِّن رَّسُلِهِ ۚ وَقَالُوا سَمِعْنَا وَأَطَعْنَا ۖ غُفْرَانَكَ رَبَّنَا وَإِلَيْكَ الْمَصِيرُ (285) لَا يُكَلِّفُ اللَّهُ نَفْسًا إِلَّا وُسْعَهَا ۚ لَهَا مَا كَسَبَتْ وَعَلَيْهَا مَا اكْتَسَبَتْ ۗ رَبَّنَا لَا تُؤَاخِذْنَا إِن نَّسِينَا أَوْ أَخْطَأْنَا ۚ رَبَّنَا وَلَا تَحْمِلْ عَلَيْنَا إِصْرًا كَمَا حَمَلْتَهُ عَلَى الَّذِينَ مِن قَبْلِنَا ۚ رَبَّنَا وَلَا تُحَمِّلْنَا مَا لَا طَاقَةَ لَنَا بِهِ ۖ وَاعْفُ عَنَّا وَاغْفِرْ لَنَا وَارْحَمْنَا ۚ أَنتَ مَوْلَانَا فَانصُرْنَا عَلَى الْقَوْمِ الْكَافِرِينَ (286)" +
                    "\n\n✦ ✦ ✦\n\n" +
                    "۞ من أدعية الأنبياء في القرآن ۞\n\n" +
                    "• دعاء آدم عليه السلام:\nرَبَّنَا ظَلَمْنَا أَنفُسَنَا وَإِن لَّمْ تَغْفِرْ لَنَا وَتَرْحَمْنَا لَنَكُونَنَّ مِنَ الْخَاسِرِينَ\n\n" +
                    "• دعاء نوح عليه السلام:\nرَّبِّ اغْفِرْ لِي وَلِوَالِدَيَّ وَلِمَن دَخَلَ بَيْتِيَ مُؤْمِنًا وَلِلْمُؤْمِنِينَ وَالْمُؤْمِنَاتِ\n\n" +
                    "• دعاء إبراهيم عليه السلام:\nرَبِّ اجْعَلْنِي مُقِيمَ الصَّلَاةِ وَمِن ذُرِّيَّتِي ۚ رَبَّنَا وَتَقَبَّلْ دُعَاءِ * رَبَّنَا اغْفِرْ لِي وَلِوَالِدَيَّ وَلِلْمُؤْمِنِينَ يَوْمَ يَقُومُ الْحِسَابُ\n\n" +
                    "• دعاء موسى عليه السلام:\nرَبِّ اشْرَحْ لِي صَدْرِي * وَيَسِّرْ لِي أَمْرِي * وَاحْلُلْ عُقْدَةً مِّن لِّسَانِي * يَفْقَهُوا قَوْلِي\n\n" +
                    "• دعاء يونس عليه السلام:\nلَّا إِلَٰهَ إِلَّا أَنتَ سُبْحَانَكَ إِنِّي كُنتُ مِنَ الظَّالِمِينَ\n\n" +
                    "• دعاء أيوب عليه السلام:\nأَنِّي مَسَّنِيَ الضُّرُّ وَأَنتَ أَرْحَمُ الرَّاحِمِينَ\n\n" +
                    "• دعاء سليمان عليه السلام:\nرَبِّ أَوْزِعْنِي أَنْ أَشْكُرَ نِعْمَتَكَ الَّتِي أَنْعَمْتَ عَلَيَّ وَعَلَىٰ وَالِدَيَّ وَأَنْ أَعْمَلَ صَالِحًا تَرْضَاهُ وَأَدْخِلْنِي بِرَحْمَتِكَ فِي عِبَادِكَ الصَّالِحِينَ\n\n" +
                    "• دعاء زكريا عليه السلام:\nرَبِّ لَا تَذَرْنِي فَرْدًا وَأَنتَ خَيْرُ الْوَارِثِينَ" +
                    "\n\n✦ ✦ ✦\n\n" +
                    "۞ أذكار الصباح والمساء ۞\n\n" +
                    "• سيد الاستغفار:\nاللَّهُمَّ أَنْتَ رَبِّي لَا إِلَهَ إِلَّا أَنْتَ، خَلَقْتَنِي وَأَنَا عَبْدُكَ، وَأَنَا عَلَى عَهْدِكَ وَوَعْدِكَ مَا اسْتَطَعْتُ، أَعُوذُ بِكَ مِنْ شَرِّ مَا صَنَعْتُ، أَبُوءُ لَكَ بِنِعْمَتِكَ عَلَيَّ، وَأَبُوءُ لَكَ بِذَنْبِي فَاغْفِرْ لِي، فَإِنَّهُ لَا يَغْفِرُ الذُّنُوبَ إِلَّا أَنْتَ.\n\n" +
                    "• التحصين (3 مرات):\nبِسْمِ اللَّهِ الَّذِي لَا يَضُرُّ مَعَ اسْمِهِ شَيْءٌ فِي الْأَرْضِ وَلَا فِي السَّمَاءِ وَهُوَ السَّمِيعُ الْعَلِيمُ.\n\n" +
                    "• الرضا بالله (3 مرات):\nرَضِيتُ بِاللَّهِ رَبًّا، وَبِالْإِسْلَامِ دِينًا، وَبِمُحَمَّدٍ ﷺ نَبِيًّا.\n\n" +
                    "• دعاء العافية:\nاللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَافِيَةَ فِي الدُّنْيَا وَالْآخِرَةِ، اللَّهُمَّ إِنِّي أَسْأَلُكَ الْعَفْوَ وَالْعَافِيَةَ فِي دِينِي وَدُنْيَايَ وَأَهْلِي وَمَالِي، اللَّهُمَّ اسْتُرْ عَوْرَاتِي وَآمِنْ رَوْعَاتِي، اللَّهُمَّ احْفَظْنِي مِنْ بَيْنِ يَدَيَّ وَمِنْ خَلْفِي وَعَنْ يَمِينِي وَعَنْ شِمَالِي وَمِنْ فَوْقِي، وَأَعُوذُ بِعَظَمَتِكَ أَنْ أُغْتَالَ مِنْ تَحْتِي.\n\n" +
                    "• تفويض الأمر (7 مرات):\nحَسْبِيَ اللَّهُ لَا إِلَهَ إِلَّا هُوَ عَلَيْهِ تَوَكَّلْتُ وَهُوَ رَبُّ الْعَرْشِ الْعَظِيمِ.\n\n" +
                    "• التسبيح المضاعف (3 مرات):\nسُبْحَانَ اللَّهِ وَبِحَمْدِهِ: عَدَدَ خَلْقِهِ، وَرِضَا نَفْسِهِ، وَزِنَةَ عَرْشِهِ، وَمِدَادَ كَلِمَاتِهِ.\n\n" +
                    "• الاستعاذة من الهم:\nاللَّهُمَّ إِنِّي أَعُوذُ بِكَ مِنَ الْهَمِّ وَالْحَزَنِ، وَأَعُوذُ بِكَ مِنَ الْعَجْزِ وَالْكَسَلِ، وَأَعُوذُ بِكَ مِنَ الْجُبْنِ وَالْبُخْلِ، وَأَعُوذُ بِكَ مِنْ غَلَبَةِ الدَّيْنِ وَقَهْرِ الرِّجَالِ." +
                    "\n\n✦ ✦ ✦\n\n" +
                    "۞ أذكار الاستيقاظ والنوم ۞\n\n" +
                    "• عند الاستيقاظ:\nالْحَمْدُ لِلَّهِ الَّذِي أَحْيَانَا بَعْدَ مَا أَمَاتَنَا وَإِلَيْهِ النُّشُورُ.\n\n" +
                    "• الاستيقاظ في الليل:\nلَا إِلَهَ إِلَّا اللَّهُ وَحْدَهُ لَا شَرِيكَ لَهُ، لَهُ الْمُلْكُ وَلَهُ الْحَمْدُ، وَهُوَ عَلَى كُلِّ شَيْءٍ قَدِيرٌ، الْحَمْدُ لِلَّهِ، وَسُبْحَانَ اللَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ، وَلَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ.\n\n" +
                    "• عند النوم:\nبِاسْمِكَ اللَّهُمَّ أَمُوتُ وَأَحْيَا.\n\n" +
                    "• تفويض النفس عند النوم:\nاللَّهُمَّ أَسْلَمْتُ نَفْسِي إِلَيْكَ، وَفَوَّضْتُ أَمْرِي إِلَيْكَ، وَوَجَّهْتُ وَجْهِي إِلَيْكَ، وَأَلْجَأْتُ ظَهْرِي إِلَيْكَ، رَغْبَةً وَرَهْبَةً إِلَيْكَ، لَا مَلْجَأَ وَلَا مَنْجَا مِنْكَ إِلَّا إِلَيْكَ، آمَنْتُ بِكِتَابِكَ الَّذِي أَنْزَلْتَ، وَبِنَبِيِّكَ الَّذِي أَرْسَلْتَ." +
                    "\n\n✦ ✦ ✦\n\n" +
                    "۞ أحاديث نبوية للتأمل والتعلم ۞\n\n" +
                    "• قال رسول الله ﷺ: «أَحَبُّ الْكَلَامِ إِلَى اللَّهِ أَرْبَعٌ: سُبْحَانَ اللَّهِ، وَالْحَمْدُ لِلَّهِ، وَلَا إِلَهَ إِلَّا اللَّهُ، وَاللَّهُ أَكْبَرُ، لَا يَضُرُّكَ بِأَيِّهِنَّ بَدَأْتَ» (رواه مسلم).\n\n" +
                    "• قال رسول الله ﷺ: «يَا عَبْدَ اللَّهِ بْنَ قَيْسٍ، أَلَا أَدُلُّكَ عَلَى كَنْزٍ مِنْ كُنُوزِ الْجَنَّةِ؟» فقلت: بلى يا رسول الله، قال: «قُلْ: لَا حَوْلَ وَلَا قُوَّةَ إِلَّا بِاللَّهِ» (متفق عليه).\n\n" +
                    "• قال رسول الله ﷺ: «مَنْ قَالَ: سُبْحَانَ اللَّهِ الْعَظِيمِ وَبِحَمْدِهِ، غُرِسَتْ لَهُ نَخْلَةٌ فِي الْجَنَّةِ» (رواه الترمذي).\n\n" +
                    "• قال رسول الله ﷺ: «كَلِمَتَانِ خَفِيفَتَانِ عَلَى اللِّسَانِ، ثَقِيلَتَانِ فِي الْمِيزَانِ، حَبِيبَتَانِ إِلَى الرَّحْمَنِ: سُبْحَانَ اللَّهِ وَبِحَمْدِهِ، سُبْحَانَ اللَّهِ الْعَظِيمِ» (متفق عليه).\n\n" +
                    "• قال رسول الله ﷺ: «مَنْ صَلَّى عَلَيَّ صَلَاةً صَلَّى اللَّهُ عَلَيْهِ بِهَا عَشْرًا» (رواه مسلم).";

            
            quranView.setText(prayerAdviceText);

            
            new AlertDialog.Builder(this)
                    .setTitle("🕌 وقت الخلوة والصلاة")
                    .setMessage("اختر وجهتك الآن:")
                    .setCancelable(false)
                    .setPositiveButton("🕌 أغلق الهاتف واذهب لصلاة الجماعة", (dialog, which) -> {
                        quranView.setText(prayerAdviceText);
                        Toast.makeText(this, "أحسن الله إليك، بادر إلى المسجد وتوضأ", Toast.LENGTH_LONG).show();
                    })
                    .setNegativeButton("📖 البقاء لقراءة القرآن والأذكار", (dialog, which) -> {
                        quranView.setText(fullAdhkarText);
                    })
                    .show();

            if (activeTimer != null) activeTimer.cancel();
            activeTimer = new CountDownTimer(remaining, 1000) {
                @Override
                public void onTick(long millisUntilFinished) {
                    long mins = (millisUntilFinished / 1000) / 60;
                    long secs = (millisUntilFinished / 1000) % 60;
                    timerText.setText(String.format(Locale.US, "🔒 التطبيقات مقفلة الآن  |  المتبقي: %02d:%02d", mins, secs));
                }

                @Override
                public void onFinish() {
                    startLockBtn.setEnabled(true);
                    timerText.setText("✨ تقبل الله طاعتكم! تم فك القفل ✨");
                    quranView.setText("");
                    quranView.setBackground(null);
                }
            }.start();
        }
    }

    @Override
    public void onBackPressed() {
        long lockEndTime = prefs.getLong("lock_end_time", 0);
        if (System.currentTimeMillis() < lockEndTime) {
            Toast.makeText(this, "لا يمكنك الخروج حتى ينتهي وقت الصلاة!", Toast.LENGTH_SHORT).show();
        } else {
            super.onBackPressed();
        }
    }
}