package com.voctex.data.currency;

import android.content.Context;
import android.content.SharedPreferences;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.concurrent.TimeUnit;

import org.json.JSONException;

/** 管理汇率缓存、有效期及远端数据源。 */
public final class CurrencyRepository {
    private static final String URL_RATES = "https://api.frankfurter.dev/v2/rates?providers=ecb";
    private final SharedPreferences cache;

    /** 复用旧版缓存文件和键名。 */
    public CurrencyRepository(Context context) {
        cache = context.getSharedPreferences("currency", Context.MODE_PRIVATE);
    }

    /** 返回已校验的缓存，无效时清除过期数据并返回空。 */
    public ExchangeRates cached() {
        String saved = cache.getString("rates", null);
        if (saved == null) return null;
        try {
            return new ExchangeRates(saved);
        } catch (JSONException | NumberFormatException invalid) {
            cache.edit().remove("rates").remove("fetched").apply();
            return null;
        }
    }

    /** 上次抓取距今超过一小时或设备时钟回退时需要刷新。 */
    public boolean expired() {
        long age = System.currentTimeMillis() - cache.getLong("fetched", 0);
        return age < 0 || age >= TimeUnit.HOURS.toMillis(1);
    }

    /** 在工作线程获取并验证新报价，仅在成功时覆盖现有缓存。 */
    public ExchangeRates refresh() throws IOException, JSONException {
        String json = download();
        ExchangeRates updated = new ExchangeRates(json);
        cache.edit().putString("rates", json).putLong("fetched", System.currentTimeMillis()).apply();
        return updated;
    }

    /** 下载欧洲央行的公开参考汇率，返回原始 JSON，网络或 HTTP 错误时抛出异常。 */
    private static String download() throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(URL_RATES).openConnection();
        try {
            connection.setConnectTimeout(8000);
            connection.setReadTimeout(8000);
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) {
                throw new IOException("HTTP " + connection.getResponseCode());
            }
            try (BufferedReader reader = new BufferedReader(
                    new InputStreamReader(connection.getInputStream(), "UTF-8"))) {
                StringBuilder json = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) json.append(line);
                return json.toString();
            }
        } finally {
            connection.disconnect();
        }
    }
}
