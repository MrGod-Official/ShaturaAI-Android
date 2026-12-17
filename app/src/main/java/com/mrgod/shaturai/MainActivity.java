package com.mrgod.shaturai;

import android.app.Activity;
import android.app.DownloadManager;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.inputmethod.EditorInfo;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MainActivity extends Activity {

    static final int BG = 0xFF121220;
    static final int CARD = 0xFF28283C;
    static final int INPUT_BG = 0xFF1E1E30;
    static final int BORDER = 0xFF3C3C5A;
    static final int ACCENT = 0xFF5A8CFF;
    static final int GOLD = 0xFFFFC83C;
    static final int TEXT = 0xFFE6E6F5;
    static final int TEXT2 = 0xFFA0A0B4;
    static final int USER_BUBBLE = 0xFF34478F;

    static final String AI_URL = "https://text.pollinations.ai/openai";
    static final String KOTICK_API = "https://api.github.com/repos/MrGod-Official/kotick-launcher-releases/releases/latest";
    static final String KOTICK_RELEASES = "https://github.com/MrGod-Official/kotick-launcher-releases/releases/latest";

    static class KnowledgeEntry {
        String keys;
        String answer;
        String category;

        KnowledgeEntry(String keys, String answer, String category) {
            this.keys = keys;
            this.answer = answer;
            this.category = category;
        }
    }

    SharedPreferences prefs;
    final Handler main = new Handler(Looper.getMainLooper());
    final Random rnd = new Random();
    final List<KnowledgeEntry> knowledge = new ArrayList<>();
    final List<String[]> history = new ArrayList<>();

    boolean internetOn = true;
    String userName = "";

    View chatView, projectsView, settingsView;
    Button tabChat, tabProjects, tabSettings;
    LinearLayout messagesBox;
    ScrollView chatScroll;
    EditText input;
    int currentTab = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        prefs = getSharedPreferences("shatura", MODE_PRIVATE);
        internetOn = prefs.getBoolean("internet", true);
        userName = prefs.getString("userName", "");

        loadKnowledge();
        loadHistory();

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setBackgroundColor(BG);

        FrameLayout content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        chatView = buildChat();
        projectsView = buildProjects();
        settingsView = buildSettings();
        content.addView(chatView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.addView(projectsView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        content.addView(settingsView, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        LinearLayout tabs = new LinearLayout(this);
        tabs.setOrientation(LinearLayout.HORIZONTAL);
        tabs.setBackgroundColor(0xFF18182A);
        tabs.setPadding(dp(6), dp(6), dp(6), dp(6));
        tabChat = makeTab("💬  Чат", 0);
        tabProjects = makeTab("🚀  Проекты", 1);
        tabSettings = makeTab("⚙️  Настройки", 2);
        LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, dp(46), 1f);
        tlp.setMargins(dp(4), 0, dp(4), 0);
        tabs.addView(tabChat, tlp);
        LinearLayout.LayoutParams tlp2 = new LinearLayout.LayoutParams(0, dp(46), 1f);
        tlp2.setMargins(dp(4), 0, dp(4), 0);
        tabs.addView(tabProjects, tlp2);
        LinearLayout.LayoutParams tlp3 = new LinearLayout.LayoutParams(0, dp(46), 1f);
        tlp3.setMargins(dp(4), 0, dp(4), 0);
        tabs.addView(tabSettings, tlp3);
        root.addView(tabs, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(root);

        if (history.isEmpty()) {
            addBubble("Привет! Я Shatura AI 🤖 Чем помочь?", false);
        } else {
            for (String[] e : history) {
                if (e[0] != null && !e[0].isEmpty()) addBubble(e[0], true);
                if (e[1] != null && !e[1].isEmpty()) addBubble(e[1], false);
            }
        }
        showTab(0);
    }

    // ==================== Оформление ====================

    int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    GradientDrawable round(int color, float radiusDp, int strokeColor) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(radiusDp));
        if (strokeColor != 0) g.setStroke(dp(1), strokeColor);
        return g;
    }

    private Button styledButton(String text, int bg, int textColor, int stroke) {
        Button b = new Button(this);
        b.setText(text);
        b.setAllCaps(false);
        b.setTextColor(textColor);
        b.setTextSize(15);
        b.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        b.setBackground(round(bg, 14, stroke));
        b.setPadding(dp(14), dp(10), dp(14), dp(10));
        b.setMinHeight(dp(46));
        b.setElevation(0);
        b.setStateListAnimator(null);
        return b;
    }

    private TextView textView(String text, int color, float sizeSp, boolean bold) {
        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextColor(color);
        tv.setTextSize(sizeSp);
        if (bold) tv.setTypeface(Typeface.create("sans-serif", Typeface.BOLD));
        tv.setLineSpacing(dp(2), 1f);
        return tv;
    }

    // ==================== Вкладки ====================

    private Button makeTab(String text, final int index) {
        Button b = styledButton(text, 0x00000000, TEXT2, 0);
        b.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showTab(index);
            }
        });
        return b;
    }

    private void showTab(int index) {
        currentTab = index;
        chatView.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        projectsView.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        settingsView.setVisibility(index == 2 ? View.VISIBLE : View.GONE);

        Button[] tabs = new Button[]{tabChat, tabProjects, tabSettings};
        for (int i = 0; i < tabs.length; i++) {
            if (tabs[i] == null) continue;
            if (i == index) {
                tabs[i].setBackground(round(ACCENT, 12, 0));
                tabs[i].setTextColor(0xFFFFFFFF);
            } else {
                tabs[i].setBackground(round(0xFF232338, 12, 0));
                tabs[i].setTextColor(TEXT2);
            }
        }
    }

    // ==================== Чат ====================

    private View buildChat() {
        LinearLayout chat = new LinearLayout(this);
        chat.setOrientation(LinearLayout.VERTICAL);

        TextView title = textView("🤖  Shatura AI", ACCENT, 22, true);
        title.setPadding(dp(16), dp(12), dp(16), dp(4));

        chatScroll = new ScrollView(this);
        chatScroll.setFillViewport(true);
        messagesBox = new LinearLayout(this);
        messagesBox.setOrientation(LinearLayout.VERTICAL);
        messagesBox.setPadding(dp(8), dp(6), dp(8), dp(6));
        chatScroll.addView(messagesBox, new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(dp(8), dp(8), dp(8), dp(8));

        input = new EditText(this);
        input.setHint("Сообщение…");
        input.setHintTextColor(TEXT2);
        input.setTextColor(TEXT);
        input.setTextSize(15);
        input.setBackground(round(INPUT_BG, 14, BORDER));
        input.setPadding(dp(14), dp(10), dp(14), dp(10));
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setImeOptions(EditorInfo.IME_ACTION_SEND);
        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEND) {
                    sendMessage();
                    return true;
                }
                return false;
            }
        });
        row.addView(input, new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        Button send = styledButton("➤", ACCENT, 0xFFFFFFFF, 0);
        send.setTextSize(18);
        send.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                sendMessage();
            }
        });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(dp(54), dp(46));
        sp.setMargins(dp(8), 0, 0, 0);
        row.addView(send, sp);

        chat.addView(title);
        chat.addView(chatScroll, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));
        chat.addView(row);
        return chat;
    }

    private TextView addBubble(String text, boolean user) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(user ? Gravity.END : Gravity.START);
        row.setPadding(dp(4), dp(3), dp(4), dp(3));

        TextView tv = new TextView(this);
        tv.setText(text);
        tv.setTextSize(15);
        tv.setTextColor(TEXT);
        tv.setPadding(dp(12), dp(9), dp(12), dp(9));
        tv.setBackground(round(user ? USER_BUBBLE : CARD, 16, user ? 0 : BORDER));
        int maxW = (int) (getResources().getDisplayMetrics().widthPixels * 0.84);
        tv.setMaxWidth(maxW);
        tv.setTextIsSelectable(true);

        row.addView(tv);
        messagesBox.addView(row);
        scrollToBottom();
        return tv;
    }

    private void scrollToBottom() {
        chatScroll.post(new Runnable() {
            @Override
            public void run() {
                chatScroll.fullScroll(View.FOCUS_DOWN);
            }
        });
    }

    private void sendMessage() {
        final String text = input.getText().toString().trim();
        if (text.isEmpty()) return;
        input.setText("");

        addBubble(text, true);
        final String[] entry = new String[]{text, ""};
        history.add(entry);
        while (history.size() > 40) history.remove(0);

        final TextView pending = addBubble("⏳ Думаю…", false);

        new Thread(new Runnable() {
            @Override
            public void run() {
                final String answer = respond(text);
                entry[1] = answer;
                saveHistory();
                main.post(new Runnable() {
                    @Override
                    public void run() {
                        pending.setText(answer);
                        scrollToBottom();
                    }
                });
            }
        }).start();
    }

    // ==================== Логика ответов ====================

    private String respond(String raw) {
        String low = raw.toLowerCase(new Locale("ru")).trim();

        if (isGreeting(low)) {
            return userName.isEmpty()
                    ? "Привет! 👋 Я Shatura AI. Чем могу помочь?"
                    : "Привет, " + userName + "! 👋 Чем могу помочь?";
        }

        if (low.contains("который час") || low.contains("сколько времени")
                || low.equals("время") || low.equals("сколько время")) {
            return "🕒 Сейчас " + new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        }

        if (low.contains("какое сегодня число") || low.contains("какая сегодня дата")
                || low.equals("дата") || low.contains("какой сегодня день")) {
            String[] months = {"января", "февраля", "марта", "апреля", "мая", "июня",
                    "июля", "августа", "сентября", "октября", "ноября", "декабря"};
            Date now = new Date();
            java.util.Calendar c = java.util.Calendar.getInstance();
            c.setTime(now);
            return "📅 Сегодня " + c.get(java.util.Calendar.DAY_OF_MONTH) + " "
                    + months[c.get(java.util.Calendar.MONTH)] + " " + c.get(java.util.Calendar.YEAR) + " года";
        }

        String math = tryMath(low);
        if (math != null) return math;

        KnowledgeEntry hit = findKnowledge(low);

        if (internetOn) {
            String ai = askAi(raw, hit);
            if (ai != null && !ai.isEmpty()) return "🤖 " + ai;
        }

        if (hit != null) {
            String reply = "📚 " + hit.answer;
            if (hit.category != null && !hit.category.isEmpty()) {
                reply += "\n\n(база знаний: " + hit.category + ")";
            }
            return reply;
        }

        if (internetOn) {
            String wiki = tryWiki(raw);
            if (wiki != null) return wiki;
        }

        String[] fallbacks = {
                "🤔 Интересный вопрос! Попробуй сформулировать по-другому.",
                "🤔 Я не совсем понял. Может, спросишь иначе?",
                "💡 Попробуй спросить о Шатуре, попросить решить задачу или поискать информацию.",
                "😊 Я всё ещё учусь! Попробуй задать вопрос по-другому."
        };
        return fallbacks[rnd.nextInt(fallbacks.length)];
    }

    private boolean isGreeting(String low) {
        return Pattern.compile("(^|\\s)(привет|прив|здравствуй\\w*|здарова|добрый (день|вечер)|доброе утро|хай|hello|hi|hey)(\\s|$|[!.?])")
                .matcher(low).find();
    }

    private String tryMath(String low) {
        String expr = low.replace("сколько будет", "").replace("посчитай", "").replace("=", "").trim();
        Matcher m = Pattern.compile("^(-?\\d+(?:[.,]\\d+)?)\\s*([+\\-*/×÷])\\s*(-?\\d+(?:[.,]\\d+)?)$").matcher(expr);
        if (!m.matches()) return null;
        try {
            double a = Double.parseDouble(m.group(1).replace(',', '.'));
            double b = Double.parseDouble(m.group(3).replace(',', '.'));
            char op = m.group(2).charAt(0);
            double res;
            switch (op) {
                case '+': res = a + b; break;
                case '-': res = a - b; break;
                case '*': case '×': res = a * b; break;
                case '/': case '÷':
                    if (b == 0) return "🧮 На ноль делить нельзя! 😱";
                    res = a / b;
                    break;
                default: return null;
            }
            String resStr = Math.abs(res - Math.rint(res)) < 1e-9
                    ? String.valueOf((long) Math.rint(res))
                    : String.format(Locale.US, "%.6f", res).replaceAll("0+$", "").replaceAll("\\.$", "");
            return "🧮 " + fmtNum(a) + " " + m.group(2) + " " + fmtNum(b) + " = " + resStr;
        } catch (Exception e) {
            return null;
        }
    }

    private String fmtNum(double v) {
        if (Math.abs(v - Math.rint(v)) < 1e-9) return String.valueOf((long) Math.rint(v));
        return String.valueOf(v);
    }

    private KnowledgeEntry findKnowledge(String low) {
        KnowledgeEntry best = null;
        int bestScore = 0;
        for (KnowledgeEntry e : knowledge) {
            int score = 0;
            String[] keys = e.keys.split("\\|");
            for (String k : keys) {
                k = k.trim();
                if (k.length() < 4) continue;
                int matched = 0;
                if (low.contains(k)) matched = k.length();
                else if (k.length() >= 6 && low.contains(k.substring(0, k.length() - 2))) matched = k.length() - 2;
                else if (k.length() >= 5 && low.contains(k.substring(0, k.length() - 1))) matched = k.length() - 1;
                if (matched >= 4) score += 10 + matched * 3;
            }
            if (score > bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return bestScore >= 22 ? best : null;
    }

    private String askAi(String inputText, KnowledgeEntry k) {
        try {
            StringBuilder sys = new StringBuilder();
            sys.append("Ты — Shatura AI, умный помощник внутри приложения для города Шатура (Московская область). ");
            sys.append("У тебя широкие знания: история, география, наука, техника и программирование, право России, здоровье, быт. ");
            sys.append("Отвечай по-русски, точно и по делу, без воды и без придуманных ссылок. ");
            sys.append("На простой вопрос — 2–4 предложения, на сложный — структурированный ответ до 10 предложений. ");
            sys.append("Если просят код — давай рабочий пример. Если не уверен в факте — честно предупреди об этом.");
            if (!userName.isEmpty()) sys.append(" Пользователя зовут ").append(userName).append(".");
            if (k != null) {
                sys.append("\n\nФакты из локальной базы знаний приложения (считай их верными, используй в ответе, если они относятся к вопросу):\n");
                sys.append(k.answer);
            }

            JSONArray msgs = new JSONArray();
            msgs.put(new JSONObject().put("role", "system").put("content", sys.toString()));
            int from = Math.max(0, history.size() - 8);
            for (int i = from; i < history.size() - 1; i++) {
                String u = history.get(i)[0];
                String b = history.get(i)[1];
                if (u == null || u.isEmpty()) continue;
                msgs.put(new JSONObject().put("role", "user").put("content", u));
                if (b != null && !b.isEmpty()) {
                    msgs.put(new JSONObject().put("role", "assistant").put("content", b));
                }
            }
            msgs.put(new JSONObject().put("role", "user").put("content", inputText));

            JSONObject body = new JSONObject();
            body.put("model", "openai");
            body.put("messages", msgs);
            body.put("max_tokens", 900);
            body.put("temperature", 0.6);

            String resp = httpPost(AI_URL, body.toString());
            if (resp == null || resp.isEmpty()) return null;

            JSONObject j = new JSONObject(resp);
            if (!j.has("choices")) return null;
            JSONObject msg = j.getJSONArray("choices").getJSONObject(0).getJSONObject("message");
            String text = sanitize(msg.optString("content", "")).trim();
            if (text.isEmpty()) return null;

            String lt = text.toLowerCase();
            if (lt.contains("не совсем понял") || lt.contains("попробуй сформулировать")
                    || lt.contains("спросишь иначе")) {
                return null;
            }
            if (text.length() > 1600) text = text.substring(0, 1600) + "…";
            return text;
        } catch (Exception e) {
            return null;
        }
    }

    private String sanitize(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        boolean prevBad = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            boolean bad = c == '\uFFFD' || (c < 0x20 && c != '\n' && c != '\t') || Character.isSurrogate(c) && false;
            if (bad) {
                if (!prevBad) sb.append(' ');
                prevBad = true;
            } else {
                sb.append(c);
                prevBad = false;
            }
        }
        return sb.toString().replaceAll(" {2,}", " ");
    }

    private String tryWiki(String raw) {
        String low = raw.toLowerCase(new Locale("ru"));
        boolean fact = low.contains("что такое") || low.contains("кто такой")
                || low.contains("кто такая") || low.contains("кто такие");
        if (!fact) return null;

        String topic = extractTopic(raw);
        if (topic.length() < 3 || topic.length() > 60) return null;

        try {
            String url = "https://ru.wikipedia.org/api/rest_v1/page/summary/"
                    + URLEncoder.encode(topic, "UTF-8").replace("+", "%20");
            String resp = httpGet(url, "application/json");
            if (resp == null) return null;
            JSONObject j = new JSONObject(resp);
            String extract = j.optString("extract", "");
            if (extract.isEmpty()) return null;
            if (extract.length() > 800) extract = extract.substring(0, 800) + "…";
            return "📖 Wikipedia: " + extract;
        } catch (Exception e) {
            return null;
        }
    }

    private String extractTopic(String raw) {
        String t = raw.trim();
        while (t.endsWith("?") || t.endsWith("!") || t.endsWith(".") || t.endsWith(" ")) {
            t = t.substring(0, t.length() - 1);
        }
        String low = t.toLowerCase(new Locale("ru"));
        String[] prefixes = {"расскажи мне про ", "расскажи мне о ", "расскажи про ", "расскажи о ",
                "объясни, что такое ", "объясни что такое ", "что такое ", "кто такой ",
                "кто такая ", "кто такие ", "что значит "};
        for (String p : prefixes) {
            if (low.startsWith(p)) {
                t = t.substring(p.length()).trim();
                break;
            }
        }
        return t;
    }

    // ==================== HTTP ====================

    private String httpPost(String urlStr, String body) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(60000);
            conn.setDoOutput(true);
            conn.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            conn.setRequestProperty("User-Agent", "ShaturaAI-Android/1.0");
            byte[] data = body.getBytes(StandardCharsets.UTF_8);
            conn.setFixedLengthStreamingMode(data.length);
            OutputStream os = conn.getOutputStream();
            os.write(data);
            os.flush();
            os.close();
            return readResponse(conn);
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String httpGet(String urlStr, String accept) {
        HttpURLConnection conn = null;
        try {
            URL url = new URL(urlStr);
            conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(20000);
            conn.setReadTimeout(45000);
            conn.setInstanceFollowRedirects(true);
            conn.setRequestProperty("Accept", accept);
            conn.setRequestProperty("User-Agent", "ShaturaAI-Android/1.0");
            return readResponse(conn);
        } catch (Exception e) {
            return null;
        } finally {
            if (conn != null) conn.disconnect();
        }
    }

    private String readResponse(HttpURLConnection conn) {
        try {
            int code = conn.getResponseCode();
            InputStream is = (code >= 200 && code < 300) ? conn.getInputStream() : conn.getErrorStream();
            if (is == null) return null;
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line).append('\n');
            br.close();
            if (code < 200 || code >= 300) return null;
            return sb.toString();
        } catch (Exception e) {
            return null;
        }
    }

    // ==================== База знаний ====================

    private void loadKnowledge() {
        knowledge.clear();
        try {
            InputStream is = getAssets().open("knowledge.txt");
            BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8));
            String line;
            while ((line = br.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty() || line.startsWith("#")) continue;
                int eq = line.indexOf('=');
                if (eq <= 0) continue;
                String keys = line.substring(0, eq).trim().toLowerCase(new Locale("ru"));
                String ans = line.substring(eq + 1).trim().replace("\\n", "\n");
                if (!keys.isEmpty() && !ans.isEmpty()) {
                    knowledge.add(new KnowledgeEntry(keys, ans, "знания"));
                }
            }
            br.close();
        } catch (Exception e) {
            // файл отсутствует — работаем без локальной базы
        }
    }

    // ==================== История ====================

    private void loadHistory() {
        history.clear();
        String raw = prefs.getString("history", "");
        if (raw == null || raw.isEmpty()) return;
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject o = arr.getJSONObject(i);
                history.add(new String[]{o.optString("u", ""), o.optString("b", "")});
            }
        } catch (Exception e) {
            history.clear();
        }
    }

    private void saveHistory() {
        try {
            JSONArray arr = new JSONArray();
            for (String[] e : history) {
                arr.put(new JSONObject().put("u", e[0] == null ? "" : e[0]).put("b", e[1] == null ? "" : e[1]));
            }
            prefs.edit().putString("history", arr.toString()).apply();
        } catch (Exception e) {
            // ignore
        }
    }

    // ==================== Проекты ====================

    private View buildProjects() {
        ScrollView sv = new ScrollView(this);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(14), dp(14), dp(14), dp(14));

        TextView title = textView("🚀 Наши проекты", ACCENT, 24, true);
        title.setGravity(Gravity.CENTER);
        TextView sub = textView("Проекты команды God3D Company", TEXT2, 13, false);
        sub.setGravity(Gravity.CENTER);

        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setBackground(round(CARD, 18, BORDER));
        card.setPadding(dp(16), dp(16), dp(16), dp(16));

        ImageView logo = new ImageView(this);
        logo.setImageResource(R.drawable.kotick_logo);
        logo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        logo.setClipToOutline(true);
        GradientDrawable logoBg = round(INPUT_BG, 22, BORDER);
        logo.setBackground(logoBg);
        LinearLayout.LayoutParams llp = new LinearLayout.LayoutParams(dp(96), dp(96));
        llp.gravity = Gravity.CENTER_HORIZONTAL;
        card.addView(logo, llp);

        TextView name = textView("Kotick Launcher", GOLD, 21, true);
        name.setPadding(0, dp(10), 0, 0);
        card.addView(name);

        TextView meta = textView("Windows · Electron + React + TypeScript · сборки на GitHub", TEXT2, 12, false);
        card.addView(meta);

        TextView desc = textView("Уютный лаунчер для Minecraft: выбор версии игры, сборки и моды, профили игроков и автообновление.", TEXT, 14, false);
        desc.setPadding(0, dp(8), 0, 0);
        card.addView(desc);

        TextView feats = textView("✓ Запуск Minecraft нужной версии\n✓ Модпаки и загрузка модов\n✓ Авторизация и профили\n✓ Автообновление через GitHub Releases", TEXT2, 13, false);
        feats.setPadding(0, dp(8), 0, dp(12));
        card.addView(feats);

        Button install = styledButton("⬇ Установить", ACCENT, 0xFFFFFFFF, 0);
        install.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                installKotick();
            }
        });
        card.addView(install, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button gh = styledButton("GitHub", CARD, TEXT, BORDER);
        gh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl(KOTICK_RELEASES);
            }
        });
        LinearLayout.LayoutParams ghlp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        ghlp.setMargins(0, dp(8), 0, 0);
        card.addView(gh, ghlp);

        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(0, dp(14), 0, 0);
        wrap.addView(title, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(sub, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        wrap.addView(card, clp);
        sv.addView(wrap);
        return sv;
    }

    private void openUrl(String url) {
        try {
            Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
            startActivity(i);
        } catch (Exception e) {
            toast("Не удалось открыть ссылку");
        }
    }

    private void installKotick() {
        toast("Ищу сборку на GitHub…");
        new Thread(new Runnable() {
            @Override
            public void run() {
                String url = null, name = null, version = "";
                try {
                    String resp = httpGet(KOTICK_API, "application/vnd.github+json");
                    if (resp != null && !resp.isEmpty()) {
                        JSONObject j = new JSONObject(resp);
                        version = j.optString("tag_name", "");
                        JSONArray assets = j.optJSONArray("assets");
                        String zipUrl = null, zipName = null;
                        if (assets != null) {
                            for (int i = 0; i < assets.length(); i++) {
                                JSONObject a = assets.getJSONObject(i);
                                String n = a.optString("name", "");
                                String u = a.optString("browser_download_url", "");
                                String ln = n.toLowerCase();
                                if (ln.endsWith(".exe") && url == null) {
                                    url = u;
                                    name = n;
                                } else if (ln.endsWith(".zip") && zipUrl == null) {
                                    zipUrl = u;
                                    zipName = n;
                                }
                            }
                        }
                        if (url == null) {
                            url = zipUrl;
                            name = zipName;
                        }
                    }
                } catch (Exception ignored) {
                }

                if (url == null || name == null) {
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            toast("Релизы недоступны — открываю страницу в браузере");
                            openUrl(KOTICK_RELEASES);
                        }
                    });
                    return;
                }

                final String fname = name;
                final String ver = version;
                try {
                    DownloadManager dm = (DownloadManager) getSystemService(Context.DOWNLOAD_SERVICE);
                    DownloadManager.Request req = new DownloadManager.Request(Uri.parse(url));
                    req.setTitle("Kotick Launcher " + ver);
                    req.setDescription("Установочный файл Kotick Launcher");
                    req.setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED);
                    req.setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fname);
                    dm.enqueue(req);
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            toast("Скачивание началось: " + fname + "\nФайл появится в «Загрузках»");
                        }
                    });
                } catch (Exception e) {
                    main.post(new Runnable() {
                        @Override
                        public void run() {
                            openUrl(KOTICK_RELEASES);
                        }
                    });
                }
            }
        }).start();
    }

    // ==================== Настройки ====================

    private View buildSettings() {
        ScrollView sv = new ScrollView(this);
        LinearLayout wrap = new LinearLayout(this);
        wrap.setOrientation(LinearLayout.VERTICAL);
        wrap.setPadding(dp(18), dp(16), dp(18), dp(16));

        TextView title = textView("⚙️ Настройки", ACCENT, 22, true);
        wrap.addView(title);

        TextView label = textView("Как вас зовут", TEXT2, 13, false);
        label.setPadding(0, dp(16), 0, dp(6));
        wrap.addView(label);

        final EditText nameInput = new EditText(this);
        nameInput.setText(userName);
        nameInput.setHint("Имя");
        nameInput.setTextColor(TEXT);
        nameInput.setHintTextColor(TEXT2);
        nameInput.setTextSize(15);
        nameInput.setSingleLine(true);
        nameInput.setBackground(round(INPUT_BG, 14, BORDER));
        nameInput.setPadding(dp(14), dp(10), dp(14), dp(10));
        wrap.addView(nameInput, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        Button save = styledButton("Сохранить", ACCENT, 0xFFFFFFFF, 0);
        save.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                userName = nameInput.getText().toString().trim();
                prefs.edit().putString("userName", userName).apply();
                toast("Сохранено");
            }
        });
        LinearLayout.LayoutParams slp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        slp.setMargins(0, dp(10), 0, 0);
        wrap.addView(save, slp);

        final CheckBox internet = new CheckBox(this);
        internet.setText("Использовать интернет и ИИ");
        internet.setTextColor(TEXT);
        internet.setTextSize(15);
        internet.setChecked(internetOn);
        internet.setPadding(0, dp(14), 0, 0);
        internet.setOnCheckedChangeListener(new android.widget.CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(android.widget.CompoundButton buttonView, boolean isChecked) {
                internetOn = isChecked;
                prefs.edit().putBoolean("internet", isChecked).apply();
            }
        });
        wrap.addView(internet);

        Button clear = styledButton("Очистить историю чата", CARD, TEXT, BORDER);
        clear.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                history.clear();
                prefs.edit().remove("history").apply();
                messagesBox.removeAllViews();
                addBubble("История очищена. Привет! Я Shatura AI 🤖", false);
                toast("История очищена");
            }
        });
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        clp.setMargins(0, dp(16), 0, 0);
        wrap.addView(clear, clp);

        TextView aboutTitle = textView("О приложении", GOLD, 16, true);
        aboutTitle.setPadding(0, dp(24), 0, dp(6));
        wrap.addView(aboutTitle);

        TextView about = textView("Shatura AI Mobile 1.0\n"
                + "Локальная база знаний: " + knowledge.size() + " тем\n"
                + "Помощник: бесплатный ИИ + Wikipedia\n"
                + "Разработчик: MrGod\n"
                + "Город Шатура, Московская область", TEXT2, 14, false);
        wrap.addView(about);

        sv.addView(wrap);
        return sv;
    }

    private void toast(String text) {
        Toast.makeText(this, text, Toast.LENGTH_LONG).show();
    }
}
