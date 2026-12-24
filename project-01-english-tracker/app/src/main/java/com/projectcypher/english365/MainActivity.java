package com.projectcypher.english365;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.Gravity;
import android.view.View;
import android.view.animation.DecelerateInterpolator;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.zip.GZIPInputStream;

public class MainActivity extends Activity {
    private static final int BG = 0xFF080B14;
    private static final int PANEL = 0xFF111827;
    private static final int PANEL_ALT = 0xFF151E30;
    private static final int TEXT = 0xFFF2F5FF;
    private static final int MUTED = 0xFF8994AA;
    private static final int ACCENT = 0xFF8B9CFF;
    private static final int CYAN = 0xFF55D6C2;
    private static final int LINE = 0xFF273249;
    private static final String PREFS = "project_01_tracker";
    private static final String STATE_KEY = "daily_records_v1";

    private final List<Day> days = new ArrayList<>();
    private final Map<Integer, DayState> states = new HashMap<>();
    private FrameLayout contentHost;
    private LinearLayout navBar;
    private String activeTab = "calendar";
    private Day openedDay;
    private int selectedMonth = 0; // January 2027 is Day 1 of the plan.

    @Override public void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getWindow().setStatusBarColor(BG);
        getWindow().setNavigationBarColor(BG);
        getWindow().getDecorView().setSystemUiVisibility(0);
        loadPlan();
        loadStates();
        buildShell();
        renderCalendar();
    }

    private void loadPlan() {
        try (InputStream encoded = getAssets().open("calendar.csv.gz.b64");
             BufferedReader encodedReader = new BufferedReader(new InputStreamReader(encoded, StandardCharsets.UTF_8))) {
            StringBuilder packed = new StringBuilder();
            String part;
            while ((part = encodedReader.readLine()) != null) packed.append(part);
            byte[] compressed = Base64.getDecoder().decode(packed.toString());
            try (InputStream in = new GZIPInputStream(new java.io.ByteArrayInputStream(compressed));
                 BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                String line;
                boolean header = true;
                while ((line = reader.readLine()) != null) {
                    if (header) { header = false; continue; }
                    List<String> c = parseCsvLine(line);
                    if (c.size() < 20) continue;
                    Day d = new Day();
                    d.number = integer(c.get(0)); d.date = c.get(1); d.week = integer(c.get(2));
                    d.level = c.get(3); d.theme = c.get(4); d.dayType = c.get(5); d.pillar = c.get(6);
                    d.mission = c.get(7); d.hook = c.get(8); d.filming = c.get(9); d.criteria = c.get(10);
                    d.difficulty = c.get(11); d.planPractice = c.get(12); d.planPublished = c.get(13);
                    d.planUrl = c.get(14); d.planScore = c.get(15); d.planMistake = c.get(16);
                    d.planLearned = c.get(17); d.planNext = c.get(18); d.notes = c.get(19);
                    days.add(d);
                }
            }
        } catch (Exception e) {
            Toast.makeText(this, "Could not load the calendar.", Toast.LENGTH_LONG).show();
        }
    }

    private List<String> parseCsvLine(String line) {
        List<String> out = new ArrayList<>();
        StringBuilder cell = new StringBuilder();
        boolean quoted = false;
        for (int i = 0; i < line.length(); i++) {
            char ch = line.charAt(i);
            if (ch == '"') {
                if (quoted && i + 1 < line.length() && line.charAt(i + 1) == '"') { cell.append('"'); i++; }
                else quoted = !quoted;
            } else if (ch == ',' && !quoted) {
                out.add(cell.toString()); cell.setLength(0);
            } else cell.append(ch);
        }
        out.add(cell.toString());
        return out;
    }

    private int integer(String value) {
        try { return Integer.parseInt(value.trim()); } catch (Exception ignored) { return 0; }
    }

    private void loadStates() {
        String raw = getSharedPreferences(PREFS, MODE_PRIVATE).getString(STATE_KEY, "{}");
        try {
            JSONObject all = new JSONObject(raw);
            java.util.Iterator<String> keys = all.keys();
            while (keys.hasNext()) {
                String key = keys.next();
                JSONObject o = all.getJSONObject(key);
                DayState s = new DayState();
                s.practice = o.optBoolean("practice", false);
                s.published = o.optBoolean("published", false);
                s.url = o.optString("url", "");
                s.score = o.optInt("score", 0);
                s.mistake = o.optString("mistake", "");
                s.learned = o.optString("learned", "");
                s.next = o.optString("next", "");
                s.notes = o.optString("notes", "");
                states.put(integer(key), s);
            }
        } catch (JSONException ignored) { }
    }

    private DayState stateFor(int day) {
        DayState s = states.get(day);
        if (s == null) { s = new DayState(); states.put(day, s); }
        return s;
    }

    private void saveStates() {
        JSONObject all = new JSONObject();
        try {
            for (Map.Entry<Integer, DayState> e : states.entrySet()) {
                DayState s = e.getValue();
                JSONObject o = new JSONObject();
                o.put("practice", s.practice); o.put("published", s.published); o.put("url", s.url);
                o.put("score", s.score); o.put("mistake", s.mistake); o.put("learned", s.learned);
                o.put("next", s.next); o.put("notes", s.notes);
                all.put(String.valueOf(e.getKey()), o);
            }
        } catch (JSONException ignored) { }
        getSharedPreferences(PREFS, MODE_PRIVATE).edit().putString(STATE_KEY, all.toString()).apply();
    }

    private void buildShell() {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);
        contentHost = new FrameLayout(this);
        root.addView(contentHost, new LinearLayout.LayoutParams(-1, 0, 1));
        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setPadding(dp(12), dp(8), dp(12), dp(10));
        navBar.setBackgroundColor(0xFF0D1320);
        root.addView(navBar, new LinearLayout.LayoutParams(-1, dp(72)));
        setContentView(root);
        buildNav();
    }

    private void buildNav() {
        navBar.removeAllViews();
        addNavItem("calendar", "▦", "Calendar");
        addNavItem("progress", "◒", "Progress");
        addNavItem("settings", "⚙", "Settings");
    }

    private void addNavItem(String tab, String symbol, String label) {
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setClickable(true);
        item.setFocusable(true);
        int color = activeTab.equals(tab) ? ACCENT : MUTED;
        TextView icon = text(symbol, 21, color, true);
        icon.setGravity(Gravity.CENTER);
        TextView title = text(label, 12, color, activeTab.equals(tab));
        title.setGravity(Gravity.CENTER);
        item.addView(icon);
        item.addView(title);
        item.setOnClickListener(v -> {
            openedDay = null;
            activeTab = tab;
            buildNav();
            animateToTab(tab);
        });
        navBar.addView(item, new LinearLayout.LayoutParams(0, -1, 1));
    }

    private void animateToTab(String tab) {
        View next;
        if ("calendar".equals(tab)) next = calendarView();
        else if ("progress".equals(tab)) next = progressView();
        else next = settingsView();
        contentHost.removeAllViews();
        next.setAlpha(0.45f);
        next.setTranslationY(dp(12));
        contentHost.addView(next);
        next.animate().alpha(1f).translationY(0).setDuration(220).setInterpolator(new DecelerateInterpolator()).start();
    }

    private void renderCalendar() { show(calendarView()); }
    private void show(View view) { contentHost.removeAllViews(); contentHost.addView(view); }

    private View calendarView() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        LinearLayout body = pageColumn();
        body.setPadding(dp(14), dp(16), dp(14), dp(24));
        scroll.addView(body);

        body.addView(kicker("PROJECT 01  /  ENGLISH 365"));
        LinearLayout titleRow = new LinearLayout(this);
        titleRow.setGravity(Gravity.CENTER_VERTICAL);
        titleRow.addView(text("2027", 34, TEXT, true), new LinearLayout.LayoutParams(0, -2, 1));
        titleRow.addView(pill("365 DAYS", CYAN));
        body.addView(titleRow, topParams(3));
        body.addView(text("Your content plan, mapped to the calendar year.", 14, MUTED, false), topParams(3));

        LinearLayout summary = cardColumn();
        LinearLayout summaryRow = new LinearLayout(this);
        summaryRow.setGravity(Gravity.CENTER_VERTICAL);
        summaryRow.addView(text(countPractice() + " / 365 practiced", 17, TEXT, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        summaryRow.addView(text(countPublished() + " published", 13, CYAN, true));
        summary.addView(summaryRow);
        ProgressBar progress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        progress.setMax(365);
        progress.setProgress(countPractice());
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(ACCENT));
        progress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(LINE));
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(-1, dp(6));
        progressParams.topMargin = dp(12);
        summary.addView(progress, progressParams);
        body.addView(summary, topParams(14));

        LinearLayout monthHeader = new LinearLayout(this);
        monthHeader.setGravity(Gravity.CENTER_VERTICAL);
        monthHeader.setPadding(dp(2), dp(14), dp(2), dp(10));

        TextView previous = text("‹", 31, selectedMonth == 0 ? MUTED : ACCENT, true);
        previous.setGravity(Gravity.CENTER);
        previous.setBackground(round(PANEL_ALT, dp(13), LINE, dp(1)));
        monthHeader.addView(previous, new LinearLayout.LayoutParams(dp(48), dp(44)));
        previous.setEnabled(selectedMonth > 0);
        previous.setOnClickListener(v -> {
            if (selectedMonth > 0) {
                selectedMonth--;
                animateToTab("calendar");
            }
        });

        LinearLayout monthTitle = new LinearLayout(this);
        monthTitle.setOrientation(LinearLayout.VERTICAL);
        monthTitle.setGravity(Gravity.CENTER);
        TextView monthName = text(monthName(selectedMonth).toUpperCase(Locale.US), 17, TEXT, true);
        monthName.setGravity(Gravity.CENTER);
        TextView monthSub = text("2027  ·  DAY " + String.format(Locale.US, "%03d", firstPlanDayOfMonth(selectedMonth)),
                10, MUTED, true);
        monthSub.setGravity(Gravity.CENTER);
        monthTitle.addView(monthName);
        monthTitle.addView(monthSub, topParams(2));
        monthHeader.addView(monthTitle, new LinearLayout.LayoutParams(0, -2, 1));

        TextView next = text("›", 31, selectedMonth == 11 ? MUTED : ACCENT, true);
        next.setGravity(Gravity.CENTER);
        next.setBackground(round(PANEL_ALT, dp(13), LINE, dp(1)));
        monthHeader.addView(next, new LinearLayout.LayoutParams(dp(48), dp(44)));
        next.setEnabled(selectedMonth < 11);
        next.setOnClickListener(v -> {
            if (selectedMonth < 11) {
                selectedMonth++;
                animateToTab("calendar");
            }
        });
        body.addView(monthHeader);

        LinearLayout weekdayRow = new LinearLayout(this);
        String[] weekdays = {"SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"};
        for (String weekday : weekdays) {
            TextView label = text(weekday, 10, MUTED, true);
            label.setGravity(Gravity.CENTER);
            weekdayRow.addView(label, new LinearLayout.LayoutParams(0, dp(28), 1));
        }
        body.addView(weekdayRow);

        java.util.Calendar month = new java.util.GregorianCalendar(2027, selectedMonth, 1);
        int offset = month.get(java.util.Calendar.DAY_OF_WEEK) - 1;
        int daysInMonth = month.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
        int rows = (offset + daysInMonth + 6) / 7;
        LinearLayout calendarGrid = new LinearLayout(this);
        calendarGrid.setOrientation(LinearLayout.VERTICAL);
        calendarGrid.setPadding(0, dp(4), 0, dp(4));

        for (int row = 0; row < rows; row++) {
            LinearLayout week = new LinearLayout(this);
            week.setOrientation(LinearLayout.HORIZONTAL);
            for (int col = 0; col < 7; col++) {
                int cell = row * 7 + col;
                int date = cell - offset + 1;
                if (date < 1 || date > daysInMonth) {
                    View blank = new View(this);
                    LinearLayout.LayoutParams blankParams = new LinearLayout.LayoutParams(0, dp(57), 1);
                    blankParams.setMargins(dp(2), dp(2), dp(2), dp(2));
                    week.addView(blank, blankParams);
                    continue;
                }

                java.util.Calendar dateCalendar = new java.util.GregorianCalendar(2027, selectedMonth, date);
                final int planDay = dateCalendar.get(java.util.Calendar.DAY_OF_YEAR);
                DayState state = stateFor(planDay);
                boolean isPublished = state.published;
                boolean isPracticed = state.practice;
                int tileBackground = isPublished ? 0xFF12332F : (isPracticed ? 0xFF202A49 : PANEL);
                int tileStroke = isPublished ? 0xFF317F70 : (isPracticed ? 0xFF5268A8 : LINE);
                int tileText = isPublished ? CYAN : (isPracticed ? ACCENT : TEXT);

                LinearLayout tile = new LinearLayout(this);
                tile.setOrientation(LinearLayout.VERTICAL);
                tile.setGravity(Gravity.CENTER);
                tile.setBackground(round(tileBackground, dp(12), tileStroke, dp(1)));
                tile.setClickable(true);
                tile.setFocusable(true);
                TextView dateNumber = text(String.valueOf(date), 16, tileText, true);
                dateNumber.setGravity(Gravity.CENTER);
                TextView dayNumber = text("D" + String.format(Locale.US, "%03d", planDay), 8, MUTED, true);
                dayNumber.setGravity(Gravity.CENTER);
                tile.addView(dateNumber);
                tile.addView(dayNumber);
                tile.setContentDescription(monthName(selectedMonth) + " " + date + ", 2027, plan day " + planDay);
                tile.setOnClickListener(v -> openDay(planDay));

                LinearLayout.LayoutParams tileParams = new LinearLayout.LayoutParams(0, dp(57), 1);
                tileParams.setMargins(dp(2), dp(2), dp(2), dp(2));
                week.addView(tile, tileParams);
            }
            calendarGrid.addView(week, new LinearLayout.LayoutParams(-1, -2));
        }
        body.addView(calendarGrid);

        LinearLayout legend = new LinearLayout(this);
        legend.setGravity(Gravity.CENTER_VERTICAL);
        legend.setPadding(dp(3), dp(10), dp(3), 0);
        legend.addView(legendDot(ACCENT));
        legend.addView(text("Practice", 11, MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));
        legend.addView(legendDot(CYAN));
        legend.addView(text("Published", 11, MUTED, false), new LinearLayout.LayoutParams(0, -2, 1));
        legend.addView(legendDot(LINE));
        legend.addView(text("Not started", 11, MUTED, false));
        body.addView(legend);

        body.addView(sectionLabel("THE PLAN", "Tap any date to open that exact day's challenge and tracker."));
        body.addView(text("January 1, 2027 = Day 1  ·  December 31, 2027 = Day 365",
                12, MUTED, false));
        return scroll;
    }

    private String monthName(int month) {
        String[] names = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        return names[Math.max(0, Math.min(11, month))];
    }

    private int firstPlanDayOfMonth(int month) {
        return new java.util.GregorianCalendar(2027, month, 1).get(java.util.Calendar.DAY_OF_YEAR);
    }

    private View legendDot(int color) {
        TextView dot = text("●", 11, color, true);
        dot.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.leftMargin = dp(7);
        p.rightMargin = dp(5);
        dot.setLayoutParams(p);
        return dot;
    }

    private String formattedPlanDate(int dayNumber) {
        java.util.Calendar date = new java.util.GregorianCalendar(2027, java.util.Calendar.JANUARY, 1);
        date.add(java.util.Calendar.DAY_OF_YEAR, Math.max(0, dayNumber - 1));
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("EEEE, MMMM d, yyyy", Locale.US);
        return format.format(date.getTime());
    }

    private void openDay(int number) {
        if (number < 1 || number > days.size()) return;
        openedDay = days.get(number - 1);
        View detail = detailView(openedDay);
        detail.setAlpha(0.4f);
        detail.setTranslationX(dp(18));
        show(detail);
        detail.animate().alpha(1f).translationX(0).setDuration(210).setInterpolator(new DecelerateInterpolator()).start();
    }

    private View detailView(Day d) {
        ScrollView scroll = new ScrollView(this);
        scroll.setClipToPadding(false);
        LinearLayout body = pageColumn();
        scroll.addView(body);

        LinearLayout back = new LinearLayout(this);
        back.setGravity(Gravity.CENTER_VERTICAL);
        back.setClickable(true);
        TextView arrow = text("‹", 32, ACCENT, false);
        back.addView(arrow);
        TextView backText = text("ALL DAYS", 12, MUTED, true);
        LinearLayout.LayoutParams btp = new LinearLayout.LayoutParams(-2, -2);
        btp.leftMargin = dp(9);
        back.addView(backText, btp);
        back.setOnClickListener(v -> { openedDay = null; renderCalendar(); });
        body.addView(back, topParams(0));

        body.addView(text(formattedPlanDate(d.number), 14, CYAN, true), topParams(16));
        body.addView(kicker(String.format(Locale.US, "DAY %03d  /  WEEK %02d", d.number, d.week)), topParams(5));
        body.addView(text(d.theme, 14, ACCENT, true), topParams(7));
        body.addView(text(d.mission, 25, TEXT, true), topParams(8));

        LinearLayout meta = new LinearLayout(this);
        meta.setOrientation(LinearLayout.HORIZONTAL);
        meta.setGravity(Gravity.CENTER_VERTICAL);
        meta.addView(pill(d.dayType, ACCENT));
        meta.addView(pill(d.pillar, CYAN));
        meta.addView(pill("Difficulty " + (d.difficulty.isEmpty() ? "—" : d.difficulty) + "/5", MUTED));
        body.addView(meta, topParams(13));

        if (!d.hook.isEmpty()) body.addView(infoCard("TIKTOK HOOK", d.hook, ACCENT));
        if (!d.filming.isEmpty()) body.addView(infoCard("FILMING CONCEPT", d.filming, TEXT));
        if (!d.criteria.isEmpty()) body.addView(infoCard("SUCCESS CRITERIA", d.criteria, CYAN));
        if (!d.notes.isEmpty()) body.addView(infoCard("PLAN NOTES", d.notes, MUTED));

        DayState s = stateFor(d.number);
        body.addView(sectionLabel("YOUR TRACKER", "These check-ins do not change the original plan."));
        LinearLayout checkCard = cardColumn();
        CheckBox practice = checkBox("Practice completed", s.practice);
        checkCard.addView(practice);
        CheckBox published = checkBox("Video published", s.published);
        checkCard.addView(published);
        practice.setOnCheckedChangeListener((b, checked) -> { s.practice = checked; saveStates(); });
        published.setOnCheckedChangeListener((b, checked) -> { s.published = checked; saveStates(); });
        body.addView(checkCard, topParams(0));

        body.addView(sectionLabel("PUBLISHING", "Paste the post link when it is live."));
        EditText url = editField("TikTok video URL", s.url, false);
        body.addView(url, topParams(0));
        bind(url, value -> { s.url = value; saveStates(); });

        body.addView(sectionLabel("PERFORMANCE", "Score what happened, not how confident you felt."));
        LinearLayout scoreCard = cardColumn();
        TextView scoreCaption = text(s.score == 0 ? "No score yet" : "Your score: " + s.score + " / 5", 14, MUTED, false);
        scoreCard.addView(scoreCaption);
        LinearLayout scoreRow = new LinearLayout(this);
        scoreRow.setGravity(Gravity.CENTER_VERTICAL);
        TextView[] scoreButtons = new TextView[5];
        for (int i = 1; i <= 5; i++) {
            final int score = i;
            TextView b = text(String.valueOf(i), 16, s.score == i ? BG : TEXT, true);
            b.setGravity(Gravity.CENTER);
            b.setBackground(round(s.score == i ? ACCENT : PANEL_ALT, dp(12), LINE, dp(1)));
            LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(0, dp(44), 1);
            sp.setMargins(dp(3), dp(12), dp(3), 0);
            scoreRow.addView(b, sp);
            scoreButtons[i - 1] = b;
            b.setOnClickListener(v -> {
                s.score = score;
                saveStates();
                scoreCaption.setText("Your score: " + score + " / 5");
                for (int x = 0; x < 5; x++) {
                    scoreButtons[x].setTextColor(x + 1 == score ? BG : TEXT);
                    scoreButtons[x].setBackground(round(x + 1 == score ? ACCENT : PANEL_ALT, dp(12), LINE, dp(1)));
                }
            });
        }
        scoreCard.addView(scoreRow);
        body.addView(scoreCard, topParams(0));

        body.addView(sectionLabel("QUICK REFLECTION", "Keep the evidence. Make the next attempt better."));
        addReflection(body, "Biggest mistake / weakness", s.mistake, "What was the main thing that went wrong?", v -> { s.mistake = v; saveStates(); });
        addReflection(body, "What I learned", s.learned, "What did this attempt teach you?", v -> { s.learned = v; saveStates(); });
        addReflection(body, "Next improvement", s.next, "What will you do differently next time?", v -> { s.next = v; saveStates(); });
        addReflection(body, "Notes", s.notes, "Anything else worth remembering...", v -> { s.notes = v; saveStates(); });
        body.addView(spacer(24));
        return scroll;
    }

    private void addReflection(LinearLayout body, String label, String value, String hint, ValueChanged changed) {
        body.addView(text(label, 14, TEXT, true), topParams(11));
        EditText field = editField(hint, value, true);
        body.addView(field, topParams(6));
        bind(field, changed);
    }

    private View progressView() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = pageColumn();
        scroll.addView(body);
        body.addView(kicker("THE EVIDENCE"));
        body.addView(text("Progress", 30, TEXT, true), topParams(5));
        body.addView(text("Track the work, not just the uploads.", 14, MUTED, false), topParams(5));
        body.addView(spacer(16));
        body.addView(statCard("PRACTICE DAYS", countPractice(), 365, ACCENT));
        body.addView(statCard("VIDEOS PUBLISHED", countPublished(), 365, CYAN));
        body.addView(statCard("DAYS FULLY COMPLETED", countFullyDone(), 365, 0xFFFFC978));
        body.addView(sectionLabel("THE FOUR PILLARS", "Practice records grouped by the plan's pillar."));
        Map<String, Integer> totals = new java.util.LinkedHashMap<>();
        Map<String, Integer> done = new java.util.LinkedHashMap<>();
        for (Day d : days) {
            String p = d.pillar.isEmpty() ? "Other" : d.pillar;
            totals.put(p, totals.containsKey(p) ? totals.get(p) + 1 : 1);
            if (stateFor(d.number).practice) done.put(p, done.containsKey(p) ? done.get(p) + 1 : 1);
        }
        for (Map.Entry<String, Integer> e : totals.entrySet()) {
            int n = done.containsKey(e.getKey()) ? done.get(e.getKey()) : 0;
            body.addView(statCard(e.getKey().toUpperCase(Locale.ROOT), n, e.getValue(), ACCENT));
        }
        int sum = 0, count = 0;
        for (DayState s : states.values()) if (s.score > 0) { sum += s.score; count++; }
        body.addView(sectionLabel("PERFORMANCE SCORE", "Based on your saved 1–5 ratings."));
        LinearLayout avg = cardColumn();
        avg.addView(text(count == 0 ? "—" : String.format(Locale.US, "%.1f / 5", (double) sum / count), 30, TEXT, true));
        avg.addView(text(count == 0 ? "No attempts scored yet." : count + " attempts rated", 13, MUTED, false), topParams(4));
        body.addView(avg);
        return scroll;
    }

    private View statCard(String label, int value, int max, int color) {
        LinearLayout box = cardColumn();
        LinearLayout r = new LinearLayout(this);
        r.setGravity(Gravity.CENTER_VERTICAL);
        r.addView(text(label, 12, MUTED, true), new LinearLayout.LayoutParams(0, -2, 1));
        r.addView(text(value + " / " + max, 17, TEXT, true));
        box.addView(r);
        ProgressBar bar = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        bar.setMax(Math.max(1, max));
        bar.setProgress(value);
        bar.setProgressTintList(android.content.res.ColorStateList.valueOf(color));
        bar.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(LINE));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, dp(6));
        p.topMargin = dp(12);
        box.addView(bar, p);
        return box;
    }

    private View settingsView() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout body = pageColumn();
        scroll.addView(body);
        body.addView(kicker("CONTROL ROOM"));
        body.addView(text("Settings", 30, TEXT, true), topParams(5));
        body.addView(text("Simple tools. Your original plan stays untouched.", 14, MUTED, false), topParams(5));
        body.addView(spacer(18));

        LinearLayout export = cardColumn();
        export.addView(text("Export your progress", 18, TEXT, true));
        export.addView(text("Share a CSV backup of your check-ins, scores, links, and reflections.", 13, MUTED, false), topParams(6));
        TextView exportButton = actionButton("EXPORT PROGRESS CSV", ACCENT);
        export.addView(exportButton, topParams(15));
        exportButton.setOnClickListener(v -> exportProgress());
        body.addView(export);

        LinearLayout privacy = cardColumn();
        privacy.addView(text("Offline by design", 18, TEXT, true));
        privacy.addView(text("The 365-day content plan is bundled read-only. Your tracking data is saved on this phone. No account or internet connection is required.", 14, MUTED, false), topParams(7));
        body.addView(privacy, topParams(12));

        LinearLayout reset = cardColumn();
        reset.addView(text("Reset tracker data", 18, TEXT, true));
        reset.addView(text("This clears your saved check-ins and reflections. The original content plan is not deleted.", 13, MUTED, false), topParams(6));
        TextView resetButton = actionButton("RESET PROGRESS", 0xFFFF8C9B);
        reset.addView(resetButton, topParams(14));
        resetButton.setOnClickListener(v -> confirmReset());
        body.addView(reset, topParams(12));

        body.addView(text("PROJECT CYPHER  ·  PROJECT 01", 11, MUTED, true), topParams(22));
        body.addView(text("Version 1.0.0  •  365 days  •  Offline tracker", 12, MUTED, false), topParams(4));
        return scroll;
    }

    private void exportProgress() {
        StringBuilder csv = new StringBuilder("Day,Practice Completed,Video Published,Video URL,Performance Score,Biggest Mistake,What I Learned,Next Improvement,Notes\n");
        for (Day d : days) {
            DayState s = stateFor(d.number);
            csv.append(d.number).append(',').append(s.practice).append(',').append(s.published).append(',')
                .append(csv(s.url)).append(',').append(s.score).append(',').append(csv(s.mistake)).append(',')
                .append(csv(s.learned)).append(',').append(csv(s.next)).append(',').append(csv(s.notes)).append('\n');
        }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/csv");
        send.putExtra(Intent.EXTRA_SUBJECT, "Project 01 English — Progress Backup");
        send.putExtra(Intent.EXTRA_TEXT, csv.toString());
        startActivity(Intent.createChooser(send, "Export progress"));
    }

    private String csv(String value) {
        return "\"" + (value == null ? "" : value.replace("\"", "\"\"")) + "\"";
    }

    private void confirmReset() {
        new AlertDialog.Builder(this)
            .setTitle("Reset all progress?")
            .setMessage("This removes saved check-ins, scores, links, and reflections from this phone. The original 365-day plan remains unchanged.")
            .setNegativeButton("Cancel", (d, w) -> d.dismiss())
            .setPositiveButton("Reset", (d, w) -> {
                states.clear();
                saveStates();
                openedDay = null;
                activeTab = "calendar";
                buildNav();
                renderCalendar();
                Toast.makeText(this, "Progress reset.", Toast.LENGTH_SHORT).show();
            }).show();
    }

    private int countPractice() {
        int n = 0;
        for (DayState s : states.values()) if (s.practice) n++;
        return n;
    }
    private int countPublished() {
        int n = 0;
        for (DayState s : states.values()) if (s.published) n++;
        return n;
    }
    private int countFullyDone() {
        int n = 0;
        for (DayState s : states.values()) if (s.practice && s.published) n++;
        return n;
    }

    private LinearLayout pageColumn() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(18), dp(20), dp(18), dp(28));
        c.setClipToPadding(false);
        return c;
    }
    private LinearLayout cardColumn() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(dp(15), dp(15), dp(15), dp(15));
        c.setBackground(round(PANEL, dp(18), 0xFF1D2940, dp(1)));
        return c;
    }
    private View infoCard(String title, String content, int titleColor) {
        LinearLayout c = cardColumn();
        c.addView(text(title, 11, titleColor, true));
        c.addView(text(content, 15, TEXT, false), topParams(8));
        return wrapTop(c, 10);
    }
    private View sectionLabel(String title, String subtitle) {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(0, dp(22), 0, dp(10));
        c.addView(text(title, 12, ACCENT, true));
        c.addView(text(subtitle, 13, MUTED, false), topParams(4));
        return c;
    }
    private TextView kicker(String value) { return text(value, 11, CYAN, true); }
    private TextView text(String value, int sp, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(value == null ? "" : value);
        t.setTextSize(sp);
        t.setTextColor(color);
        t.setGravity(Gravity.CENTER_VERTICAL);
        t.setFontFeatureSettings("kern");
        if (bold) t.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        t.setIncludeFontPadding(true);
        return t;
    }
    private TextView pill(String value, int color) {
        TextView t = text(value, 10, color, true);
        t.setPadding(dp(9), dp(6), dp(9), dp(6));
        t.setBackground(round(0xFF1A2438, dp(20), 0xFF2C3A56, dp(1)));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-2, -2);
        p.rightMargin = dp(6);
        t.setLayoutParams(p);
        return t;
    }
    private CheckBox checkBox(String label, boolean checked) {
        CheckBox c = new CheckBox(this);
        c.setText(label);
        c.setTextColor(TEXT);
        c.setTextSize(15);
        c.setChecked(checked);
        c.setButtonTintList(new android.content.res.ColorStateList(
            new int[][]{new int[]{android.R.attr.state_checked}, new int[]{}},
            new int[]{ACCENT, MUTED}));
        c.setPadding(0, dp(3), 0, dp(3));
        return c;
    }
    private EditText editField(String hint, String value, boolean multiline) {
        EditText e = new EditText(this);
        e.setTextColor(TEXT);
        e.setHintTextColor(MUTED);
        e.setTextSize(15);
        e.setHint(hint);
        e.setText(value == null ? "" : value);
        e.setSingleLine(!multiline);
        e.setPadding(dp(13), dp(12), dp(13), dp(12));
        e.setBackground(round(PANEL_ALT, dp(13), LINE, dp(1)));
        if (multiline) {
            e.setMinLines(2);
            e.setMaxLines(5);
            e.setGravity(Gravity.TOP | Gravity.START);
        }
        return e;
    }
    private void bind(EditText field, ValueChanged changed) {
        field.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) { changed.change(s.toString()); }
            public void afterTextChanged(Editable e) { }
        });
    }
    private TextView actionButton(String label, int color) {
        TextView b = text(label, 12, color, true);
        b.setGravity(Gravity.CENTER);
        b.setPadding(dp(14), dp(13), dp(14), dp(13));
        b.setBackground(round(0xFF202B45, dp(13), color, dp(1)));
        b.setClickable(true);
        b.setFocusable(true);
        return b;
    }
    private GradientDrawable round(int color, int radius, int stroke, int strokeWidth) {
        GradientDrawable d = new GradientDrawable();
        d.setColor(color);
        d.setCornerRadius(radius);
        d.setStroke(strokeWidth, stroke);
        return d;
    }
    private LinearLayout.LayoutParams topParams(int margin) {
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = dp(margin);
        return p;
    }
    private View wrapTop(View v, int margin) { v.setLayoutParams(topParams(margin)); return v; }
    private View spacer(int height) {
        View v = new View(this);
        v.setLayoutParams(new LinearLayout.LayoutParams(1, dp(height)));
        return v;
    }
    private int dp(float value) {
        return (int) (value * getResources().getDisplayMetrics().density + 0.5f);
    }

    @Override public void onBackPressed() {
        if (openedDay != null) {
            openedDay = null;
            renderCalendar();
            return;
        }
        if (!"calendar".equals(activeTab)) {
            activeTab = "calendar";
            buildNav();
            animateToTab("calendar");
            return;
        }
        super.onBackPressed();
    }

    private interface ValueChanged { void change(String value); }

    private static class Day {
        int number, week;
        String date="", level="", theme="", dayType="", pillar="", mission="", hook="", filming="", criteria="", difficulty="";
        String planPractice="", planPublished="", planUrl="", planScore="", planMistake="", planLearned="", planNext="", notes="";
    }
    private static class DayState {
        boolean practice, published;
        int score;
        String url="", mistake="", learned="", next="", notes="";
    }
}
