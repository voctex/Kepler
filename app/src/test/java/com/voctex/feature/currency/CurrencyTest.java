package com.voctex.feature.currency;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.widget.EditText;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.ViewModelProvider;

import com.voctex.R;
import com.voctex.data.currency.ExchangeRates;

import java.math.BigDecimal;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.Robolectric;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowDialog;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {35, 37}, qualifiers = "zh-rCN-night")
public class CurrencyTest {
    /** 构造固定的欧元报价，测试时不依赖网络或当天汇率。 */
    private static String sampleRates() throws JSONException {
        JSONArray rows = new JSONArray();
        for (String code : ExchangeRates.CODES) {
            double rate = switch (code) {
                case "CNY" -> 8;
                case "USD" -> 1.25;
                case "JPY" -> 160;
                default -> 1;
            };
            rows.put(new JSONObject().put("base", "EUR").put("quote", code)
                    .put("rate", rate).put("date", "2026-01-05"));
        }
        return rows.toString();
    }

    /** 验证交叉汇率只在最终结果舍入，且异常报价不能替换有效缓存。 */
    @Test
    public void convertsAndRejectsInvalidQuotes() throws JSONException {
        String json = sampleRates();
        ExchangeRates rates = new ExchangeRates(json);
        assertEquals(new BigDecimal("15.63"), rates.convert(new BigDecimal("100"), "CNY", "USD", 2));
        assertEquals(new BigDecimal("10.00"), rates.convert(BigDecimal.TEN, "USD", "USD", 2));
        assertThrows(JSONException.class, () -> new ExchangeRates("[]"));
        assertThrows(JSONException.class, () -> new ExchangeRates(json.replace("1.25", "0")));
    }

    /** 在页面创建前同步写入测试汇率，验证默认金额、换向、页面恢复及刷新失败后的离线换算。 */
    @Test
    public void convertsWithSavedRatesAndRestoresDirection() throws JSONException {
        try (var controller = Robolectric.buildActivity(CurrencyActivity.class)) {
            CurrencyActivity activity = controller.get();
            var cache = activity.getApplication().getSharedPreferences("currency", Context.MODE_PRIVATE);
            assertTrue(cache.edit().putString("rates", sampleRates())
                    .putLong("fetched", System.currentTimeMillis()).commit());
            controller.setup();
            EditText amount = activity.findViewById(R.id.currency_amount);
            TextView result = activity.findViewById(R.id.currency_result);
            assertEquals("100", amount.getText().toString());
            assertEquals(CurrencyViewModel.Status.READY,
                    new ViewModelProvider(activity).get(CurrencyViewModel.class).status.getValue());
            assertEquals("15.63", result.getText().toString());
            amount.setText("");
            assertEquals("—", result.getText().toString());
            amount.setText("2.50");
            activity.findViewById(R.id.currency_swap).performClick();
            assertEquals("16.00", result.getText().toString());

            controller.recreate();
            activity = controller.get();
            result = activity.findViewById(R.id.currency_result);
            assertEquals("16.00", result.getText().toString());
            CurrencyViewModel model = new ViewModelProvider(activity).get(CurrencyViewModel.class);
            model.status.setValue(CurrencyViewModel.Status.FAILED);
            TextView status = activity.findViewById(R.id.currency_status);
            assertEquals(activity.getString(R.string.currency_cached), status.getText());
            activity.findViewById(R.id.currency_to).performClick();
            AlertDialog dialog = (AlertDialog) ShadowDialog.getLatestDialog();
            var list = dialog.getListView();
            assertTrue(list.getItemAtPosition(4).toString().startsWith("JPY"));
            list.performItemClick(list.getChildAt(4), 4, 4);
            assertEquals("320", result.getText().toString());
        }
    }
}
