package com.karishka.cestudio.control;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.InputType;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.net.HttpURLConnection;
import java.net.URL;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends Activity {
    private static final String DEFAULT_URL =
            "https://work-1-xujhdzjbqxwjhvpo.prod-runtime.all-hands.dev";

    private EditText urlInput;
    private EditText pinInput;
    private TextView statusView;
    private TextView countersView;
    private TextView botView;
    private TextView messageView;
    private Button loginButton;

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler main = new Handler(Looper.getMainLooper());
    private final CookieManager cookies = new CookieManager();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        CookieHandler.setDefault(cookies);
        setTitle("Управление сервером");
        buildUi();
        urlInput.setText(getPreferences(MODE_PRIVATE).getString("url", DEFAULT_URL));
        refreshStatus();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(32, 32, 32, 32);
        root.setBackgroundColor(Color.rgb(192, 192, 192));
        scroll.addView(root);

        TextView title = new TextView(this);
        title.setText("Управление сервером");
        title.setTextSize(28);
        title.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        title.setTextColor(Color.BLACK);
        title.setGravity(Gravity.CENTER);
        root.addView(title);

        statusView = new TextView(this);
        statusView.setTextSize(20);
        statusView.setTextColor(Color.BLACK);
        statusView.setPadding(0, 24, 0, 0);
        root.addView(statusView);

        countersView = new TextView(this);
        countersView.setTextSize(16);
        countersView.setTextColor(Color.BLACK);
        countersView.setPadding(0, 8, 0, 0);
        root.addView(countersView);

        botView = new TextView(this);
        botView.setTextSize(16);
        botView.setTextColor(Color.BLACK);
        botView.setPadding(0, 4, 0, 16);
        root.addView(botView);

        messageView = new TextView(this);
        messageView.setTextSize(14);
        messageView.setTextColor(Color.rgb(160, 0, 0));
        messageView.setPadding(0, 0, 0, 12);
        root.addView(messageView);

        urlInput = new EditText(this);
        urlInput.setHint("URL сервера");
        urlInput.setTextSize(14);
        urlInput.setSingleLine(true);
        root.addView(urlInput);

        pinInput = new EditText(this);
        pinInput.setHint("PIN из бота (/admin)");
        pinInput.setTextSize(14);
        pinInput.setInputType(
                InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_VARIATION_PASSWORD);
        pinInput.setSingleLine(true);
        root.addView(pinInput);

        loginButton = new Button(this);
        loginButton.setText("Войти");
        loginButton.setOnClickListener(v -> login());
        root.addView(loginButton);

        Button onButton = new Button(this);
        onButton.setText("Включить");
        onButton.setOnClickListener(v -> switchServer(true));
        root.addView(onButton);

        Button offButton = new Button(this);
        offButton.setText("Выключить");
        offButton.setOnClickListener(v -> switchServer(false));
        root.addView(offButton);

        Button refresh = new Button(this);
        refresh.setText("Обновить статус");
        refresh.setOnClickListener(v -> refreshStatus());
        root.addView(refresh);

        Button openSite = new Button(this);
        openSite.setText("Открыть сайт");
        openSite.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(baseUrl())));
            } catch (Exception e) {
                showMessage("Не удалось открыть сайт");
            }
        });
        root.addView(openSite);

        setContentView(scroll);
    }

    private String baseUrl() {
        String value = urlInput.getText().toString().trim();
        if (value.isEmpty()) {
            value = DEFAULT_URL;
        }
        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }
        return value;
    }

    private void showMessage(String text) {
        main.post(() -> messageView.setText(text));
    }

    private void login() {
        String pin = pinInput.getText().toString().trim();
        String base = baseUrl();
        if (pin.isEmpty()) {
            showMessage("Введите PIN");
            return;
        }
        getPreferences(MODE_PRIVATE).edit().putString("url", base).apply();
        loginButton.setEnabled(false);
        executor.execute(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(base + "/login").openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
                byte[] body = ("pin=" + URLEncoder.encode(pin, "UTF-8"))
                        .getBytes(StandardCharsets.UTF_8);
                try (OutputStream out = conn.getOutputStream()) {
                    out.write(body);
                }
                int code = conn.getResponseCode();
                if (code >= 200 && code < 400) {
                    main.post(() -> showMessage("Вход выполнен"));
                    refreshStatus();
                } else if (code == 401) {
                    showMessage("Неверный PIN");
                } else if (code == 429) {
                    showMessage("Слишком много попыток, подождите");
                } else {
                    showMessage("Ошибка входа: " + code);
                }
            } catch (Exception e) {
                showMessage("Нет связи с сервером");
            } finally {
                main.post(() -> loginButton.setEnabled(true));
            }
        });
    }

    private void switchServer(boolean on) {
        String base = baseUrl();
        executor.execute(() -> {
            try {
                String suffix = on ? "/api/on" : "/api/off";
                HttpURLConnection conn = (HttpURLConnection) new URL(base + suffix).openConnection();
                conn.setRequestMethod("POST");
                conn.setDoOutput(true);
                conn.setInstanceFollowRedirects(false);
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(20000);
                try (OutputStream out = conn.getOutputStream()) {
                    out.write(new byte[0]);
                }
                int code = conn.getResponseCode();
                String location = conn.getHeaderField("Location");
                if (code == 303 && location != null && location.contains("msg=")) {
                    showMessage(on ? "Сервер включён" : "Сервер выключен");
                    refreshStatus();
                } else if (code == 303) {
                    showMessage("Сначала войдите по PIN");
                } else if (code == 200) {
                    showMessage(on ? "Сервер включён" : "Сервер выключен");
                    refreshStatus();
                } else if (code == 401 || code == 403) {
                    showMessage("Сначала войдите по PIN");
                } else {
                    showMessage("Ошибка: " + code);
                }
            } catch (Exception e) {
                showMessage("Нет связи с сервером");
            }
        });
    }

    private void refreshStatus() {
        String base = baseUrl();
        executor.execute(() -> {
            try {
                HttpURLConnection conn = (HttpURLConnection) new URL(base + "/api/status").openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(10000);
                conn.setReadTimeout(15000);
                int code = conn.getResponseCode();
                if (code != 200) {
                    showMessage("Статус недоступен: " + code);
                    return;
                }
                JSONObject json = new JSONObject(
                        new String(readAll(conn), StandardCharsets.UTF_8));
                boolean siteOn = "on".equals(json.optString("site"));
                boolean botOn = "on".equals(json.optString("bot"));
                int count = json.optInt("count");
                int views = json.optInt("views");
                main.post(() -> {
                    statusView.setText("Сервер: " + (siteOn ? "ВКЛЮЧЁН" : "ВЫКЛЮЧЕН"));
                    statusView.setTextColor(
                            siteOn ? Color.rgb(0, 120, 0) : Color.rgb(180, 0, 0));
                    countersView.setText("Посетителей: " + count + "   Визитов: " + views);
                    botView.setText("Бот: " + (botOn ? "на связи" : "нет связи"));
                });
            } catch (Exception e) {
                showMessage("Нет связи с сервером");
            }
        });
    }

    private static byte[] readAll(HttpURLConnection conn) throws Exception {
        InputStream in = conn.getInputStream();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int read;
        while ((read = in.read(buffer)) > 0) {
            out.write(buffer, 0, read);
        }
        in.close();
        return out.toByteArray();
    }
}
