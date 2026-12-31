package com.voctex.data.history;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.TimeUnit;

/** 管理「历史上的今天」本地缓存、远端百科拉取及离线精选兜底。 */
public final class HistoryRepository {
    private static final String PREFS_NAME = "history_today";
    private static final String BAIDU_URL_FMT = "https://baike.baidu.com/cms/home/eventsOnHistory/%02d.json";
    private static final String WIKIMEDIA_URL_FMT = "https://api.wikimedia.org/feed/v1/wikipedia/%s/onthisday/all/%02d/%02d";
    private static final long CACHE_TTL_MS = TimeUnit.HOURS.toMillis(24);
    private static final String USER_AGENT = "KeplerAndroid/1.0 (HistoryToday)";

    private final SharedPreferences cache;

    public HistoryRepository(@NonNull Context context) {
        this.cache = context.getApplicationContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** 读取指定日期与语言下的有效缓存，若不存在或解析失败返回 null。 */
    @Nullable
    public List<HistoryEvent> cached(int month, int day, boolean chinese) {
        String key = dataKey(month, day, chinese);
        String raw = cache.getString(key, null);
        if (raw == null || raw.isEmpty()) {
            return null;
        }
        try {
            List<HistoryEvent> events = HistoryEvent.fromCacheJson(raw);
            return events.isEmpty() ? null : events;
        } catch (JSONException | IllegalArgumentException invalid) {
            cache.edit().remove(key).remove(timeKey(month, day, chinese)).apply();
            return null;
        }
    }

    /** 检查指定日期缓存是否已过期或设备时间被回拨。 */
    public boolean expired(int month, int day, boolean chinese) {
        long fetched = cache.getLong(timeKey(month, day, chinese), 0L);
        long age = System.currentTimeMillis() - fetched;
        return fetched <= 0L || age < 0L || age >= CACHE_TTL_MS;
    }

    /** 从远端公开百科源抓取指定日期的历史事迹，并在成功后写入本地缓存。 */
    @NonNull
    public List<HistoryEvent> fetchOnline(int month, int day, boolean chinese)
            throws IOException, JSONException {
        List<HistoryEvent> events;
        if (chinese) {
            try {
                String json = download(String.format(Locale.ROOT, BAIDU_URL_FMT, month));
                events = HistoryEvent.parseBaiduJson(json, month, day);
            } catch (IOException | JSONException primaryError) {
                String wikiJson = download(String.format(Locale.ROOT, WIKIMEDIA_URL_FMT, "zh", month, day));
                events = HistoryEvent.parseWikimediaJson(wikiJson);
            }
        } else {
            String wikiJson = download(String.format(Locale.ROOT, WIKIMEDIA_URL_FMT, "en", month, day));
            events = HistoryEvent.parseWikimediaJson(wikiJson);
        }
        if (events.isEmpty()) {
            throw new IOException("No events returned for " + month + "/" + day);
        }
        saveCache(month, day, chinese, events);
        return events;
    }

    /** 获取内置离线精选事迹作为无网络时的优雅兜底。 */
    @NonNull
    public List<HistoryEvent> builtIn(int month, int day, boolean chinese) {
        return HistoryBuiltInData.forDate(month, day, chinese);
    }

    /** 写入本地缓存，同时供测试环境注入固定数据。 */
    public void saveCache(int month, int day, boolean chinese, @NonNull List<HistoryEvent> events)
            throws JSONException {
        cache.edit()
                .putString(dataKey(month, day, chinese), HistoryEvent.toCacheJson(events))
                .putLong(timeKey(month, day, chinese), System.currentTimeMillis())
                .apply();
    }

    @NonNull
    private static String dataKey(int month, int day, boolean chinese) {
        return String.format(Locale.ROOT, "events_%s_%02d%02d", chinese ? "zh" : "en", month, day);
    }

    @NonNull
    private static String timeKey(int month, int day, boolean chinese) {
        return String.format(Locale.ROOT, "fetched_%s_%02d%02d", chinese ? "zh" : "en", month, day);
    }

    @NonNull
    private static String download(@NonNull String endpoint) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint).openConnection();
        try {
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            connection.setRequestProperty("User-Agent", USER_AGENT);
            connection.setRequestProperty("Accept", "application/json");
            int code = connection.getResponseCode();
            if (code != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + code);
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), StandardCharsets.UTF_8))) {
                StringBuilder sb = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    sb.append(line);
                }
                return sb.toString();
            }
        } finally {
            connection.disconnect();
        }
    }
}
