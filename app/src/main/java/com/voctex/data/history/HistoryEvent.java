package com.voctex.data.history;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/** 历史事迹数据模型与解析器，支持百度百科与 Wikimedia On-This-Day JSON 格式。 */
public final class HistoryEvent {
    private static final Pattern HTML_TAG = Pattern.compile("<[^>]+>");
    private static final Pattern MULTI_SPACE = Pattern.compile("\\s+");

    public enum Category {
        EVENT,
        BIRTH,
        DEATH
    }

    public final int year;
    @NonNull public final Category category;
    @NonNull public final String title;
    @NonNull public final String summary;
    @NonNull public final String link;

    public HistoryEvent(int year, @NonNull Category category, @NonNull String title,
                        @NonNull String summary, @NonNull String link) {
        this.year = year;
        this.category = category;
        this.title = title;
        this.summary = summary;
        this.link = link;
    }

    /** 计算距今多少年（跨公元前 1 年到公元 1 年不存在公元 0 年）。 */
    public int yearsAgo(int currentYear) {
        if (year <= 0) {
            return Math.max(0, currentYear - year - 1);
        }
        return Math.max(0, currentYear - year);
    }

    /** 解析百度百科历史上的今天月度 JSON，提取指定月/日的事迹并按年份降序排列。 */
    @NonNull
    public static List<HistoryEvent> parseBaiduJson(@NonNull String json, int month, int day)
            throws JSONException {
        JSONObject root = new JSONObject(json);
        String monthKey = String.format(Locale.ROOT, "%02d", month);
        String dayKey = String.format(Locale.ROOT, "%02d%02d", month, day);
        JSONObject monthObj = root.optJSONObject(monthKey);
        if (monthObj == null) {
            return Collections.emptyList();
        }
        JSONArray dayArray = monthObj.optJSONArray(dayKey);
        if (dayArray == null) {
            return Collections.emptyList();
        }
        List<HistoryEvent> result = new ArrayList<>(dayArray.length());
        for (int i = 0; i < dayArray.length(); i++) {
            JSONObject item = dayArray.optJSONObject(i);
            if (item == null) {
                continue;
            }
            int year = parseYear(item.optString("year", ""));
            String title = cleanHtml(item.optString("title", ""));
            String desc = cleanHtml(item.optString("desc", ""));
            if (title.isEmpty() && desc.isEmpty()) {
                continue;
            }
            if (title.isEmpty()) {
                title = desc;
            }
            if (desc.isEmpty()) {
                desc = title;
            }
            Category category = mapBaiduType(item.optString("type", ""));
            String link = item.optString("link", "").trim();
            result.add(new HistoryEvent(year, category, title, desc, link));
        }
        sortByYearDesc(result);
        return result;
    }

    /** 解析 Wikimedia REST API `/onthisday/all/{MM}/{DD}` JSON。 */
    @NonNull
    public static List<HistoryEvent> parseWikimediaJson(@NonNull String json) throws JSONException {
        JSONObject root = new JSONObject(json);
        List<HistoryEvent> result = new ArrayList<>();
        appendWikimediaSection(result, root.optJSONArray("selected"), Category.EVENT, 10);
        appendWikimediaSection(result, root.optJSONArray("events"), Category.EVENT, 12);
        appendWikimediaSection(result, root.optJSONArray("births"), Category.BIRTH, 6);
        appendWikimediaSection(result, root.optJSONArray("deaths"), Category.DEATH, 6);
        sortByYearDesc(result);
        return result;
    }

    private static void appendWikimediaSection(@NonNull List<HistoryEvent> out,
                                               @Nullable JSONArray array,
                                               @NonNull Category category,
                                               int limit) {
        if (array == null) {
            return;
        }
        int added = 0;
        for (int i = 0; i < array.length() && added < limit; i++) {
            JSONObject item = array.optJSONObject(i);
            if (item == null) {
                continue;
            }
            int year = item.optInt("year", 0);
            String text = cleanHtml(item.optString("text", ""));
            if (text.isEmpty()) {
                continue;
            }
            String title = text;
            String summary = text;
            String link = "";
            JSONArray pages = item.optJSONArray("pages");
            if (pages != null && pages.length() > 0) {
                JSONObject page = pages.optJSONObject(0);
                if (page != null) {
                    String pageTitle = cleanHtml(page.optString("normalizedtitle",
                            page.optString("title", "")));
                    String extract = cleanHtml(page.optString("extract", ""));
                    if (!pageTitle.isEmpty()) {
                        title = pageTitle;
                    }
                    if (!extract.isEmpty()) {
                        summary = text + "\n" + extract;
                    }
                    JSONObject urls = page.optJSONObject("content_urls");
                    if (urls != null) {
                        JSONObject mobile = urls.optJSONObject("mobile");
                        if (mobile != null) {
                            link = mobile.optString("page", "").trim();
                        }
                    }
                }
            }
            out.add(new HistoryEvent(year, category, title, summary, link));
            added++;
        }
    }

    /** 将事迹列表序列化为紧凑 JSON 供本地缓存使用。 */
    @NonNull
    public static String toCacheJson(@NonNull List<HistoryEvent> events) throws JSONException {
        JSONArray array = new JSONArray();
        for (HistoryEvent event : events) {
            JSONObject obj = new JSONObject();
            obj.put("year", event.year);
            obj.put("category", event.category.name());
            obj.put("title", event.title);
            obj.put("summary", event.summary);
            obj.put("link", event.link);
            array.put(obj);
        }
        return array.toString();
    }

    /** 从本地缓存 JSON 反序列化事迹列表。 */
    @NonNull
    public static List<HistoryEvent> fromCacheJson(@NonNull String json) throws JSONException {
        JSONArray array = new JSONArray(json);
        List<HistoryEvent> result = new ArrayList<>(array.length());
        for (int i = 0; i < array.length(); i++) {
            JSONObject obj = array.getJSONObject(i);
            int year = obj.getInt("year");
            Category category = Category.valueOf(obj.optString("category", Category.EVENT.name()));
            String title = obj.optString("title", "");
            String summary = obj.optString("summary", "");
            String link = obj.optString("link", "");
            if (!title.isEmpty()) {
                result.add(new HistoryEvent(year, category, title, summary, link));
            }
        }
        return result;
    }

    /** 去除 HTML 标签并解码常见 HTML 实体，输出干净可读文本。 */
    @NonNull
    public static String cleanHtml(@Nullable String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String stripped = HTML_TAG.matcher(raw).replaceAll("");
        stripped = stripped
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replace("&quot;", "\"")
                .replace("&#39;", "'")
                .replace("&apos;", "'")
                .replace("&mdash;", "—")
                .replace("&ndash;", "–");
        return MULTI_SPACE.matcher(stripped).replaceAll(" ").trim();
    }

    static int parseYear(@Nullable String raw) {
        if (raw == null) {
            return 0;
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            return 0;
        }
        boolean bc = trimmed.startsWith("-") || trimmed.contains("前")
                || trimmed.toUpperCase(Locale.ROOT).contains("BC");
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (Character.isDigit(c)) {
                digits.append(c);
            } else if (digits.length() > 0) {
                break;
            }
        }
        if (digits.length() == 0) {
            return 0;
        }
        try {
            int value = Integer.parseInt(digits.toString());
            return bc ? -value : value;
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    @NonNull
    private static Category mapBaiduType(@NonNull String type) {
        return switch (type.trim().toLowerCase(Locale.ROOT)) {
            case "birth" -> Category.BIRTH;
            case "death" -> Category.DEATH;
            default -> Category.EVENT;
        };
    }

    private static void sortByYearDesc(@NonNull List<HistoryEvent> list) {
        list.sort(Comparator.comparingInt((HistoryEvent e) -> e.year).reversed());
    }
}
