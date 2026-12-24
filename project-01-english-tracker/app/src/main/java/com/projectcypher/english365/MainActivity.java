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
    private static final int BG = 0xFF080B16;
    private static final int PANEL = 0xFF111A2E;
    private static final int PANEL_ALT = 0xFF17243A;
    private static final int TEXT = 0xFFF4F6FF;
    private static final int MUTED = 0xFF9AA7C0;
    private static final int ACCENT = 0xFF9B8CFF;
    private static final int CYAN = 0xFF5BE1D2;
    private static final int LINE = 0xFF2A3856;
    private static final String PREFS = "project_01_tracker";
    private static final String STATE_KEY = "daily_records_v1";
    private static final int REQUEST_RESTORE_BACKUP = 77;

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
        root.setBackground(gradientRound(0xFF080B16, 0xFF0D1730, dp(0), 0x00000000, 0));
        contentHost = new FrameLayout(this);
        contentHost.setClipToPadding(false);
        root.addView(contentHost, new LinearLayout.LayoutParams(-1, 0, 1));

        navBar = new LinearLayout(this);
        navBar.setOrientation(LinearLayout.HORIZONTAL);
        navBar.setGravity(Gravity.CENTER);
        navBar.setPadding(dp(8), dp(7), dp(8), dp(7));
        navBar.setBackground(gradientRound(0xFF17223A, 0xFF10192C, dp(22), 0xFF31405E, dp(1)));
        LinearLayout.LayoutParams navParams = new LinearLayout.LayoutParams(-1, dp(72));
        navParams.setMargins(dp(12), dp(4), dp(12), dp(9));
        root.addView(navBar, navParams);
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
        boolean selected = activeTab.equals(tab);
        LinearLayout item = new LinearLayout(this);
        item.setOrientation(LinearLayout.VERTICAL);
        item.setGravity(Gravity.CENTER);
        item.setPadding(dp(5), dp(4), dp(5), dp(4));
        item.setClickable(true);
        item.setFocusable(true);
        item.setBackground(selected ? round(0xFF27345A, dp(16), 0xFF5365A5, dp(1))
                : round(0x00000000, dp(16), 0x00000000, 0));
        int color = selected ? 0xFFC2B8FF : MUTED;
        TextView icon = text(symbol, 21, color, true);
        icon.setGravity(Gravity.CENTER);
        TextView title = text(label.toUpperCase(Locale.US), 9, color, selected);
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

        LinearLayout hero = cardColumn();
        hero.setPadding(dp(18), dp(17), dp(18), dp(17));
        hero.setBackground(gradientRound(0xFF1D2B58, 0xFF111A36, dp(22), 0xFF4C5792, dp(1)));
        LinearLayout brandRow = new LinearLayout(this);
        brandRow.setGravity(Gravity.CENTER_VERTICAL);
        android.widget.ImageView mark = new android.widget.ImageView(this);
        mark.setImageResource(com.projectcypher.english365.R.drawable.ic_launcher_legacy);
        LinearLayout.LayoutParams markParams = new LinearLayout.LayoutParams(dp(48), dp(48));
        markParams.rightMargin = dp(12);
        brandRow.addView(mark, markParams);
        LinearLayout brandText = new LinearLayout(this);
        brandText.setOrientation(LinearLayout.VERTICAL);
        brandText.addView(text("PROJECT CYPHER", 10, 0xFFB9C5FF, true));
        brandText.addView(text("PROJECT 01  /  ENGLISH 365", 12, TEXT, true), topParams(3));
        brandRow.addView(brandText, new LinearLayout.LayoutParams(0, -2, 1));
        brandRow.addView(pill("2027", CYAN));
        hero.addView(brandRow);
        hero.addView(text("The year you find your voice.", 23, TEXT, true), topParams(16));
        hero.addView(text("365 days. Real challenges. Visible progress.", 13, 0xFFB7C4E2, false), topParams(4));
        LinearLayout heroStats = new LinearLayout(this);
        heroStats.setGravity(Gravity.CENTER_VERTICAL);
        heroStats.setPadding(0, dp(17), 0, 0);
        LinearLayout practiceStat = new LinearLayout(this);
        practiceStat.setOrientation(LinearLayout.VERTICAL);
        practiceStat.addView(text(String.valueOf(countPractice()), 22, TEXT, true));
        practiceStat.addView(text("PRACTICE DAYS", 9, 0xFFB7C4E2, true), topParams(2));
        LinearLayout publishStat = new LinearLayout(this);
        publishStat.setOrientation(LinearLayout.VERTICAL);
        publishStat.addView(text(String.valueOf(countPublished()), 22, CYAN, true));
        publishStat.addView(text("VIDEOS LIVE", 9, 0xFFB7C4E2, true), topParams(2));
        heroStats.addView(practiceStat, new LinearLayout.LayoutParams(0, -2, 1));
        heroStats.addView(publishStat, new LinearLayout.LayoutParams(0, -2, 1));
        hero.addView(heroStats);
        ProgressBar heroProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        heroProgress.setMax(365);
        heroProgress.setProgress(countPractice());
        heroProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(CYAN));
        heroProgress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF354365));
        LinearLayout.LayoutParams heroProgressParams = new LinearLayout.LayoutParams(-1, dp(6));
        heroProgressParams.topMargin = dp(12);
        hero.addView(heroProgress, heroProgressParams);
        body.addView(hero, topParams(5));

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
        monthTitle.setClickable(true);
        monthTitle.setOnClickListener(v -> showMonthsPicker());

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
        TextView search = text("⌕", 25, ACCENT, true);
        search.setGravity(Gravity.CENTER);
        search.setBackground(round(PANEL_ALT, dp(13), LINE, dp(1)));
        LinearLayout.LayoutParams searchParams = new LinearLayout.LayoutParams(dp(42), dp(44));
        searchParams.leftMargin = dp(7);
        monthHeader.addView(search, searchParams);
        search.setOnClickListener(v -> showSearchDialog());
        body.addView(monthHeader);
        body.addView(text(monthProgressLabel(selectedMonth), 11, MUTED, true), topParams(0));

        LinearLayout weekdayRow = new LinearLayout(this);
        String[] weekdays = {"SUN", "MON", "TUE", "WED", "THU", "FRI", "SAT"};
        for (String weekday : weekdays) {
            TextView label = text(weekday, 10, MUTED, true);
            label.setGravity(Gravity.CENTER);
            weekdayRow.addView(label, new LinearLayout.LayoutParams(0, dp(28), 1));
        }
        LinearLayout calendarCard = cardColumn();
        calendarCard.setPadding(dp(8), dp(10), dp(8), dp(10));
        calendarCard.addView(weekdayRow);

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
        calendarCard.addView(calendarGrid);
        body.addView(calendarCard);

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

    private String monthProgressLabel(int month) {
        java.util.Calendar c = new java.util.GregorianCalendar(2027, month, 1);
        int first = c.get(java.util.Calendar.DAY_OF_YEAR);
        int count = c.getActualMaximum(java.util.Calendar.DAY_OF_MONTH);
        int practiced = 0, published = 0;
        for (int d = first; d < first + count; d++) {
            DayState state = stateFor(d);
            if (state.practice) practiced++;
            if (state.published) published++;
        }
        return String.format(Locale.US, "MONTH %02d / 12     %d PRACTICED     %d PUBLISHED",
                month + 1, practiced, published);
    }

    private void showMonthsPicker() {
        String[] months = {"January", "February", "March", "April", "May", "June",
                "July", "August", "September", "October", "November", "December"};
        new AlertDialog.Builder(this).setTitle("Jump to a month")
                .setSingleChoiceItems(months, selectedMonth, (dialog, which) -> {
                    selectedMonth = which;
                    dialog.dismiss();
                    animateToTab("calendar");
                }).setNegativeButton("Close", null).show();
    }

    private void showSearchDialog() {
        LinearLayout panel = new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(16), dp(10), dp(16), dp(8));
        EditText query = editField("Search mission, theme, pillar, or hook", "", false);
        panel.addView(query);
        ScrollView resultScroll = new ScrollView(this);
        LinearLayout results = new LinearLayout(this);
        results.setOrientation(LinearLayout.VERTICAL);
        resultScroll.addView(results);
        LinearLayout.LayoutParams resultParams = new LinearLayout.LayoutParams(-1, dp(320));
        resultParams.topMargin = dp(10);
        panel.addView(resultScroll, resultParams);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("Find a challenge")
                .setView(panel).setNegativeButton("Close", null).create();
        Runnable updateResults = () -> {
            String q = query.getText().toString().trim().toLowerCase(Locale.ROOT);
            results.removeAllViews();
            if (q.length() < 2) {
                results.addView(text("Type at least two letters to search all 365 days.", 13, MUTED, false));
                return;
            }
            int matches = 0;
            for (Day d : days) {
                String haystack = (d.mission + " " + d.theme + " " + d.pillar + " " + d.hook + " " + d.filming).toLowerCase(Locale.ROOT);
                if (!haystack.contains(q)) continue;
                LinearLayout result = new LinearLayout(this);
                result.setOrientation(LinearLayout.VERTICAL);
                result.setPadding(dp(12), dp(11), dp(12), dp(11));
                result.setBackground(round(PANEL_ALT, dp(12), LINE, dp(1)));
                result.addView(text(String.format(Locale.US, "DAY %03d  ·  %s", d.number, d.theme), 10, ACCENT, true));
                result.addView(text(d.mission, 14, TEXT, true), topParams(4));
                results.addView(result, topParams(6));
                result.setOnClickListener(v -> {
                    java.util.Calendar date = new java.util.GregorianCalendar(2027, java.util.Calendar.JANUARY, 1);
                    date.add(java.util.Calendar.DAY_OF_YEAR, d.number - 1);
                    selectedMonth = date.get(java.util.Calendar.MONTH);
                    dialog.dismiss();
                    openDay(d.number);
                });
                if (++matches == 20) break;
            }
            if (matches == 0) results.addView(text("No matching challenge found.", 13, MUTED, false));
        };
        query.addTextChangedListener(new TextWatcher() {
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            public void onTextChanged(CharSequence s, int start, int before, int count) { updateResults.run(); }
            public void afterTextChanged(Editable e) { }
        });
        dialog.setOnShowListener(d -> updateResults.run());
        dialog.show();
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
        LinearLayout dayActions = new LinearLayout(this);
        dayActions.setOrientation(LinearLayout.HORIZONTAL);
        TextView shareDayButton = actionButton("SHARE CHALLENGE", ACCENT);
        dayActions.addView(shareDayButton, new LinearLayout.LayoutParams(0, -2, 1));
        shareDayButton.setOnClickListener(v -> shareDay(d));
        if (!d.hook.isEmpty()) {
            TextView copyHookButton = actionButton("COPY HOOK", CYAN);
            LinearLayout.LayoutParams copyParams = new LinearLayout.LayoutParams(0, -2, 1);
            copyParams.leftMargin = dp(8);
            dayActions.addView(copyHookButton, copyParams);
            copyHookButton.setOnClickListener(v -> copyText("TikTok hook", d.hook));
        }
        body.addView(dayActions, topParams(13));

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
        LinearLayout dayNavigation = new LinearLayout(this);
        dayNavigation.setGravity(Gravity.CENTER_VERTICAL);
        TextView previousDay = actionButton("← PREVIOUS", MUTED);
        TextView nextDay = actionButton("NEXT DAY →", ACCENT);
        dayNavigation.addView(previousDay, new LinearLayout.LayoutParams(0, -2, 1));
        LinearLayout.LayoutParams nextDayParams = new LinearLayout.LayoutParams(0, -2, 1);
        nextDayParams.leftMargin = dp(8);
        dayNavigation.addView(nextDay, nextDayParams);
        previousDay.setEnabled(d.number > 1);
        previousDay.setAlpha(d.number > 1 ? 1f : 0.35f);
        nextDay.setEnabled(d.number < 365);
        nextDay.setAlpha(d.number < 365 ? 1f : 0.35f);
        previousDay.setOnClickListener(v -> { if (d.number > 1) openDay(d.number - 1); });
        nextDay.setOnClickListener(v -> { if (d.number < 365) openDay(d.number + 1); });
        body.addView(dayNavigation, topParams(17));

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
        body.setPadding(dp(16), dp(18), dp(16), dp(26));
        scroll.addView(body);
        body.addView(kicker("YOUR YEAR IN EVIDENCE"));
        body.addView(text("Progress", 32, TEXT, true), topParams(5));
        body.addView(text("Every check-in is proof that you showed up.", 14, MUTED, false), topParams(4));
        body.addView(spacer(15));

        LinearLayout hero = cardColumn();
        hero.setBackground(gradientRound(0xFF1E2B55, 0xFF111A34, dp(22), 0xFF48558E, dp(1)));
        hero.addView(text("YOUR 365-DAY JOURNEY", 10, 0xFFB8C5FF, true));
        hero.addView(text(countPractice() + " days of action", 25, TEXT, true), topParams(8));
        hero.addView(text(String.format(Locale.US, "%.1f%% of your practice target", countPractice() * 100.0 / 365.0),
                13, 0xFFB8C5FF, false), topParams(3));
        ProgressBar totalProgress = new ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal);
        totalProgress.setMax(365);
        totalProgress.setProgress(countPractice());
        totalProgress.setProgressTintList(android.content.res.ColorStateList.valueOf(CYAN));
        totalProgress.setProgressBackgroundTintList(android.content.res.ColorStateList.valueOf(0xFF354365));
        LinearLayout.LayoutParams progressParams = new LinearLayout.LayoutParams(-1, dp(7));
        progressParams.topMargin = dp(14);
        hero.addView(totalProgress, progressParams);
        body.addView(hero);

        LinearLayout stats = new LinearLayout(this);
        stats.setOrientation(LinearLayout.HORIZONTAL);
        stats.addView(metricCard("PRACTICED", countPractice(), "of 365 days", ACCENT),
                new LinearLayout.LayoutParams(0, -2, 1));
        stats.addView(new View(this), new LinearLayout.LayoutParams(dp(9), 1));
        stats.addView(metricCard("PUBLISHED", countPublished(), "videos live", CYAN),
                new LinearLayout.LayoutParams(0, -2, 1));
        body.addView(stats, topParams(10));

        LinearLayout completed = cardColumn();
        LinearLayout completedHead = new LinearLayout(this);
        completedHead.setGravity(Gravity.CENTER_VERTICAL);
        completedHead.addView(text("FULLY COMPLETED DAYS", 11, MUTED, true),
                new LinearLayout.LayoutParams(0, -2, 1));
        completedHead.addView(text(countFullyDone() + " / 365", 18, TEXT, true));
        completed.addView(completedHead);
        body.addView(completed, topParams(9));

        body.addView(sectionLabel("CONSISTENCY", "Your streak is based on consecutive practice days."));
        LinearLayout streak = cardColumn();
        LinearLayout streakRow = new LinearLayout(this);
        streakRow.setGravity(Gravity.CENTER_VERTICAL);
        streakRow.addView(text("✦", 28, 0xFFFFC978, true));
        LinearLayout streakText = new LinearLayout(this);
        streakText.setOrientation(LinearLayout.VERTICAL);
        streakText.addView(text(currentStreak() + " day streak", 20, TEXT, true));
        streakText.addView(text("Keep the chain alive. One honest attempt at a time.", 12, MUTED, false), topParams(3));
        LinearLayout.LayoutParams streakTextParams = new LinearLayout.LayoutParams(0, -2, 1);
        streakTextParams.leftMargin = dp(12);
        streakRow.addView(streakText, streakTextParams);
        streak.addView(streakRow);
        body.addView(streak);

        body.addView(sectionLabel("THE FOUR PILLARS", "See where your practice time is going."));
        Map<String, Integer> totals = new java.util.LinkedHashMap<>();
        Map<String, Integer> done = new java.util.LinkedHashMap<>();
        for (Day d : days) {
            String p = d.pillar.isEmpty() ? "Other" : d.pillar;
            totals.put(p, totals.containsKey(p) ? totals.get(p) + 1 : 1);
            if (stateFor(d.number).practice) done.put(p, done.containsKey(p) ? done.get(p) + 1 : 1);
        }
        for (Map.Entry<String, Integer> e : totals.entrySet()) {
            int n = done.containsKey(e.getKey()) ? done.get(e.getKey()) : 0;
            body.addView(statCard(e.getKey().toUpperCase(Locale.ROOT), n, e.getValue(), ACCENT), topParams(7));
        }
        int sum = 0, count = 0;
        for (DayState state : states.values()) if (state.score > 0) { sum += state.score; count++; }
        body.addView(sectionLabel("PERFORMANCE", "Rate the attempt you actually made."));
        LinearLayout avg = cardColumn();
        avg.addView(text(count == 0 ? "—" : String.format(Locale.US, "%.1f / 5", (double) sum / count), 30, TEXT, true));
        avg.addView(text(count == 0 ? "Your average appears after your first score." : count + " attempts scored", 13, MUTED, false), topParams(4));
        body.addView(avg);
        return scroll;
    }

    private View metricCard(String label, int value, String caption, int color) {
        LinearLayout box = cardColumn();
        box.addView(text(label, 10, MUTED, true));
        box.addView(text(String.valueOf(value), 30, color, true), topParams(5));
        box.addView(text(caption, 11, MUTED, false), topParams(1));
        return box;
    }

    private int currentStreak() {
        java.util.Calendar today = java.util.Calendar.getInstance();
        if (today.get(java.util.Calendar.YEAR) != 2027) return 0;
        int day = today.get(java.util.Calendar.DAY_OF_YEAR);
        int start = day;
        if (day >= 1 && day <= days.size() && !stateFor(day).practice) start--;
        int streak = 0;
        for (int d = start; d >= 1; d--) {
            if (!stateFor(d).practice) break;
            streak++;
        }
        return streak;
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

        LinearLayout backup = cardColumn();
        backup.addView(text("Keep a backup", 18, TEXT, true));
        backup.addView(text("Save or restore a JSON backup, or import a CSV export from the previous app.", 13, MUTED, false), topParams(6));
        TextView backupButton = actionButton("SHARE JSON BACKUP", CYAN);
        backup.addView(backupButton, topParams(14));
        backupButton.setOnClickListener(v -> exportBackupJson());
        body.addView(backup, topParams(12));
        TextView restoreButton = actionButton("RESTORE A BACKUP", ACCENT);
        backup.addView(restoreButton, topParams(8));
        restoreButton.setOnClickListener(v -> chooseBackupFile());

        LinearLayout reset = cardColumn();
        reset.addView(text("Reset tracker data", 18, TEXT, true));
        reset.addView(text("This clears your saved check-ins and reflections. The original content plan is not deleted.", 13, MUTED, false), topParams(6));
        TextView resetButton = actionButton("RESET PROGRESS", 0xFFFF8C9B);
        reset.addView(resetButton, topParams(14));
        resetButton.setOnClickListener(v -> confirmReset());
        body.addView(reset, topParams(12));

        body.addView(text("PROJECT CYPHER  ·  PROJECT 01", 11, MUTED, true), topParams(22));
        body.addView(text("Version 1.1.0  •  Release build  •  365 days  •  Offline", 12, MUTED, false), topParams(4));
        return scroll;
    }

    private void shareDay(Day d) {
        StringBuilder message = new StringBuilder();
        message.append("PROJECT 01 — ENGLISH 365\n");
        message.append("DAY ").append(String.format(Locale.US, "%03d", d.number))
                .append(" · ").append(formattedPlanDate(d.number)).append("\n\n");
        message.append(d.mission);
        if (!d.hook.isEmpty()) message.append("\n\nTikTok hook: ").append(d.hook);
        if (!d.criteria.isEmpty()) message.append("\n\nSuccess criteria: ").append(d.criteria);
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("text/plain");
        send.putExtra(Intent.EXTRA_SUBJECT, "Project 01 — Day " + d.number);
        send.putExtra(Intent.EXTRA_TEXT, message.toString());
        startActivity(Intent.createChooser(send, "Share today's challenge"));
    }

    private void copyText(String label, String value) {
        android.content.ClipboardManager clipboard =
                (android.content.ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
        clipboard.setPrimaryClip(android.content.ClipData.newPlainText(label, value));
        Toast.makeText(this, label + " copied.", Toast.LENGTH_SHORT).show();
    }

    private void chooseBackupFile() {
        Intent open = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        open.addCategory(Intent.CATEGORY_OPENABLE);
        open.setType("*/*");
        startActivityForResult(open, REQUEST_RESTORE_BACKUP);
    }

    @Override protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_RESTORE_BACKUP || resultCode != RESULT_OK || data == null || data.getData() == null) return;
        try (InputStream in = getContentResolver().openInputStream(data.getData());
             BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
            StringBuilder raw = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) raw.append(line).append('\n');
            String content = raw.toString();
            JSONObject records = null;
            try {
                JSONObject backup = new JSONObject(content);
                if ("project-01-english-365-backup".equals(backup.optString("format"))) {
                    records = backup.getJSONObject("records");
                }
            } catch (JSONException ignored) { }
            if (records == null) records = parseCsvBackup(content);
            if (records == null || records.length() == 0) {
                Toast.makeText(this, "That file is not a supported Project 01 backup.", Toast.LENGTH_LONG).show();
                return;
            }
            confirmRestoreBackup(records);
        } catch (Exception e) {
            Toast.makeText(this, "Could not read that backup file.", Toast.LENGTH_LONG).show();
        }
    }

    private JSONObject parseCsvBackup(String content) {
        try {
            String[] lines = content.split("\\r?\\n");
            if (lines.length < 2) return null;
            List<String> header = parseCsvLine(lines[0]);
            int dayCol = header.indexOf("Day");
            int practiceCol = header.indexOf("Practice Completed");
            int publishedCol = header.indexOf("Video Published");
            int urlCol = header.indexOf("Video URL");
            int scoreCol = header.indexOf("Performance Score");
            int mistakeCol = header.indexOf("Biggest Mistake");
            int learnedCol = header.indexOf("What I Learned");
            int nextCol = header.indexOf("Next Improvement");
            int notesCol = header.indexOf("Notes");
            if (dayCol < 0 || practiceCol < 0 || publishedCol < 0) return null;

            JSONObject records = new JSONObject();
            for (int i = 1; i < lines.length; i++) {
                if (lines[i].trim().isEmpty()) continue;
                List<String> cells = parseCsvLine(lines[i]);
                if (dayCol >= cells.size()) continue;
                int dayNumber = integer(cells.get(dayCol));
                if (dayNumber < 1 || dayNumber > 365) continue;
                JSONObject item = new JSONObject();
                item.put("practice", csvCell(cells, practiceCol).equalsIgnoreCase("true"));
                item.put("published", csvCell(cells, publishedCol).equalsIgnoreCase("true"));
                item.put("url", csvCell(cells, urlCol));
                item.put("score", Math.max(0, Math.min(5, integer(csvCell(cells, scoreCol)))));
                item.put("mistake", csvCell(cells, mistakeCol));
                item.put("learned", csvCell(cells, learnedCol));
                item.put("next", csvCell(cells, nextCol));
                item.put("notes", csvCell(cells, notesCol));
                records.put(String.valueOf(dayNumber), item);
            }
            return records;
        } catch (Exception ignored) {
            return null;
        }
    }

    private String csvCell(List<String> cells, int index) {
        return index >= 0 && index < cells.size() ? cells.get(index) : "";
    }

    private void confirmRestoreBackup(JSONObject records) {
        new AlertDialog.Builder(this)
                .setTitle("Restore progress backup?")
                .setMessage("Matching day records will be replaced by the backup. Other saved days will remain unchanged. The original 365-day content plan will not be changed.")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Restore", (dialog, which) -> {
                    int restored = 0;
                    java.util.Iterator<String> keys = records.keys();
                    while (keys.hasNext()) {
                        String key = keys.next();
                        int dayNumber = integer(key);
                        if (dayNumber < 1 || dayNumber > 365) continue;
                        JSONObject item = records.optJSONObject(key);
                        if (item == null) continue;
                        DayState state = new DayState();
                        state.practice = item.optBoolean("practice", false);
                        state.published = item.optBoolean("published", false);
                        state.url = item.optString("url", "");
                        state.score = Math.max(0, Math.min(5, item.optInt("score", 0)));
                        state.mistake = item.optString("mistake", "");
                        state.learned = item.optString("learned", "");
                        state.next = item.optString("next", "");
                        state.notes = item.optString("notes", "");
                        states.put(dayNumber, state);
                        restored++;
                    }
                    saveStates();
                    openedDay = null;
                    activeTab = "progress";
                    buildNav();
                    animateToTab("progress");
                    Toast.makeText(this, restored + " day records restored.", Toast.LENGTH_LONG).show();
                }).show();
    }

    private void exportBackupJson() {
        JSONObject backup = new JSONObject();
        JSONObject records = new JSONObject();
        try {
            backup.put("format", "project-01-english-365-backup");
            backup.put("version", 1);
            backup.put("createdAt", new java.text.SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US)
                    .format(new java.util.Date()));
            for (Map.Entry<Integer, DayState> entry : states.entrySet()) {
                DayState state = entry.getValue();
                JSONObject item = new JSONObject();
                item.put("practice", state.practice);
                item.put("published", state.published);
                item.put("url", state.url);
                item.put("score", state.score);
                item.put("mistake", state.mistake);
                item.put("learned", state.learned);
                item.put("next", state.next);
                item.put("notes", state.notes);
                records.put(String.valueOf(entry.getKey()), item);
            }
            backup.put("records", records);
        } catch (JSONException ignored) { }
        Intent send = new Intent(Intent.ACTION_SEND);
        send.setType("application/json");
        send.putExtra(Intent.EXTRA_SUBJECT, "Project 01 English 365 — Progress Backup");
        send.putExtra(Intent.EXTRA_TEXT, backup.toString());
        startActivity(Intent.createChooser(send, "Save your progress backup"));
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
        c.setBackground(gradientRound(0xFF172238, 0xFF111A2B, dp(18), 0xFF2A3856, dp(1)));
        return c;
    }

    private GradientDrawable gradientRound(int top, int bottom, int radius, int stroke, int strokeWidth) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{top, bottom});
        d.setCornerRadius(radius);
        if (strokeWidth > 0) d.setStroke(strokeWidth, stroke);
        return d;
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
        t.setLetterSpacing(0.005f);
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
