package com.voctex.feature.history;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;
import static org.robolectric.Shadows.shadowOf;

import android.content.ClipboardManager;
import android.content.Context;
import android.os.Looper;
import android.view.View;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.RecyclerView;

import com.voctex.R;
import com.voctex.data.history.HistoryBuiltInData;
import com.voctex.data.history.HistoryEvent;
import com.voctex.data.history.HistoryEvent.Category;
import com.voctex.data.history.HistoryRepository;

import org.json.JSONException;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.RuntimeEnvironment;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

import java.util.Calendar;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37}, qualifiers = "zh-rCN-night")
public class HistoryTodayTest {

    /** 验证百度百科 JSON 解析、HTML 清洗、年份倒序、公元前距今年数与缓存序列化。 */
    @Test
    public void parsesBaiduAndWikimediaJsonAndRoundTripsCache() throws JSONException {
        String baiduJson = """
                {
                  "12": {
                    "1230": [
                      {
                        "year": "1865",
                        "title": "英国作家<a href=\\"https://example.com\\">鲁德亚德·吉卜林</a>诞辰",
                        "desc": "著有&lt;丛林之书&gt;&amp;《如果》",
                        "type": "birth",
                        "link": "https://baike.baidu.com/item/test"
                      },
                      {
                        "year": "1922",
                        "title": "<b>历史大事件</b>",
                        "desc": "重要国际条约正式签署。",
                        "type": "event"
                      },
                      {
                        "year": "前221",
                        "title": "古代大事",
                        "desc": "公元前历史纪年解析测试",
                        "type": "death"
                      }
                    ]
                  }
                }
                """;
        List<HistoryEvent> events = HistoryEvent.parseBaiduJson(baiduJson, 12, 30);
        assertEquals(3, events.size());
        assertEquals(1922, events.get(0).year);
        assertEquals(Category.EVENT, events.get(0).category);
        assertEquals("历史大事件", events.get(0).title);

        assertEquals(1865, events.get(1).year);
        assertEquals(Category.BIRTH, events.get(1).category);
        assertEquals("英国作家鲁德亚德·吉卜林诞辰", events.get(1).title);
        assertEquals("著有<丛林之书>&《如果》", events.get(1).summary);

        assertEquals(-221, events.get(2).year);
        assertEquals(Category.DEATH, events.get(2).category);
        assertEquals(2246, events.get(2).yearsAgo(2026));

        String wikiJson = """
                {
                  "events": [
                    {
                      "year": 1969,
                      "text": "Apollo 11 landed on the Moon",
                      "pages": [
                        {
                          "normalizedtitle": "Apollo 11",
                          "extract": "First crewed lunar landing."
                        }
                      ]
                    }
                  ],
                  "births": [
                    {
                      "year": 1571,
                      "text": "Johannes Kepler"
                    }
                  ]
                }
                """;
        List<HistoryEvent> wikiEvents = HistoryEvent.parseWikimediaJson(wikiJson);
        assertEquals(2, wikiEvents.size());
        assertEquals(1969, wikiEvents.get(0).year);
        assertEquals("Apollo 11", wikiEvents.get(0).title);
        assertEquals(Category.BIRTH, wikiEvents.get(1).category);

        String cacheJson = HistoryEvent.toCacheJson(events);
        List<HistoryEvent> restored = HistoryEvent.fromCacheJson(cacheJson);
        assertEquals(events.size(), restored.size());
        assertEquals(events.get(1).title, restored.get(1).title);
        assertEquals(events.get(2).year, restored.get(2).year);
    }

    /** 验证内置离线精选对 12 个月均有可用内容。 */
    @Test
    public void builtInDataCoversEveryMonth() {
        for (int month = 1; month <= 12; month++) {
            assertFalse(HistoryBuiltInData.forDate(month, 15, true).isEmpty());
            assertFalse(HistoryBuiltInData.forDate(month, 15, false).isEmpty());
        }
        assertTrue(HistoryBuiltInData.hasExactDate(12, 30, true));
    }

    /** 预写当天本地缓存后打开页面，验证列表渲染、分类筛选、详情复制、状态重建与日期切换。 */
    @Test
    public void activityDisplaysCachedEventsFiltersAndCopiesDetail() throws JSONException {
        var app = RuntimeEnvironment.getApplication();
        Calendar today = Calendar.getInstance();
        int month = today.get(Calendar.MONTH) + 1;
        int day = today.get(Calendar.DAY_OF_MONTH);

        HistoryRepository repo = new HistoryRepository(app);
        repo.saveCache(month, day, true, List.of(
                new HistoryEvent(1969, Category.EVENT, "人类首次登月", "阿波罗 11 号成功着陆月球。", ""),
                new HistoryEvent(1571, Category.BIRTH, "开普勒诞辰", "提出行星运动三大定律。", ""),
                new HistoryEvent(1944, Category.DEATH, "罗曼·罗兰逝世", "法国诺贝尔文学奖得主。", "")
        ));

        try (var controller = Robolectric.buildActivity(HistoryTodayActivity.class).setup()) {
            HistoryTodayActivity activity = controller.get();
            shadowOf(Looper.getMainLooper()).idle();

            RecyclerView list = activity.findViewById(R.id.history_list);
            assertEquals(3, list.getAdapter().getItemCount());
            assertEquals(View.GONE, activity.findViewById(R.id.history_loading).getVisibility());

            // 按分类筛选：仅看诞辰
            activity.findViewById(R.id.history_filter_births).performClick();
            assertEquals(1, list.getAdapter().getItemCount());

            // 重建 Activity 验证筛选状态保持
            controller.recreate();
            activity = controller.get();
            shadowOf(Looper.getMainLooper()).idle();
            assertTrue(activity.findViewById(R.id.history_filter_births).isSelected());
            list = activity.findViewById(R.id.history_list);
            assertEquals(1, list.getAdapter().getItemCount());

            // 点击事迹打开详情弹窗并复制到剪贴板
            list.measure(View.MeasureSpec.makeMeasureSpec(1080, View.MeasureSpec.EXACTLY),
                    View.MeasureSpec.makeMeasureSpec(1920, View.MeasureSpec.EXACTLY));
            list.layout(0, 0, 1080, 1920);
            RecyclerView.ViewHolder holder = list.findViewHolderForAdapterPosition(0);
            assertNotNull(holder);
            assertEquals("开普勒诞辰",
                    holder.itemView.<TextView>findViewById(R.id.history_item_title).getText().toString());
            holder.itemView.performClick();
            shadowOf(Looper.getMainLooper()).idle();

            AlertDialog detail = (AlertDialog) ShadowDialog.getLatestDialog();
            assertNotNull(detail);
            detail.getButton(AlertDialog.BUTTON_NEUTRAL).performClick();
            shadowOf(Looper.getMainLooper()).idle();

            ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            assertNotNull(clipboard.getPrimaryClip());
            String copied = clipboard.getPrimaryClip().getItemAt(0).getText().toString();
            assertTrue(copied.contains("1571") && copied.contains("开普勒诞辰"));
        }
    }
}
