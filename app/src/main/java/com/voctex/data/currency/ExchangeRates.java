package com.voctex.data.currency;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.HashMap;
import java.util.Map;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

/** 同一发布日的欧元参考汇率，所有金额均在本地换算。 */
public final class ExchangeRates {
    public static final String[] CODES = {"CNY", "USD", "EUR", "HKD", "JPY", "GBP",
            "AUD", "CAD", "SGD", "KRW", "THB", "CHF"};

    public final String date;
    private final Map<String, BigDecimal> quotes = new HashMap<>();

    /** 解析 Frankfurter 返回的欧元报价，拒绝日期不一致、非正数或缺少所需币种的数据。 */
    public ExchangeRates(String json) throws JSONException {
        JSONArray rows = new JSONArray(json);
        date = rows.getJSONObject(0).getString("date");
        quotes.put("EUR", BigDecimal.ONE);
        for (int i = 0; i < rows.length(); i++) {
            JSONObject row = rows.getJSONObject(i);
            BigDecimal rate = new BigDecimal(row.getString("rate"));
            if (!"EUR".equals(row.getString("base")) || !date.equals(row.getString("date"))
                    || rate.signum() <= 0) {
                throw new JSONException("Invalid EUR rates");
            }
            quotes.put(row.getString("quote"), rate);
        }
        for (String code : CODES) {
            if (!quotes.containsKey(code)) throw new JSONException("Missing " + code);
        }
    }

    /** 按两种货币相对欧元的报价换算金额，只在最终结果按指定小数位四舍五入。 */
    public BigDecimal convert(BigDecimal amount, String from, String to, int scale) {
        return amount.multiply(quotes.get(to)).divide(quotes.get(from), scale, RoundingMode.HALF_UP);
    }
}
