package com.voctex.feature.currency;

import android.os.Build;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.lifecycle.ViewModelProvider;

import com.voctex.R;
import com.voctex.data.currency.ExchangeRates;
import com.voctex.databinding.ActivityCurrencyBinding;

import java.math.BigDecimal;
import java.text.DecimalFormatSymbols;
import java.text.NumberFormat;
import java.util.Currency;

/** 汇率转换页，默认将人民币换算为美元。 */
public final class CurrencyActivity extends AppCompatActivity {
    private final String[] labels = new String[ExchangeRates.CODES.length];
    private CurrencyViewModel model;
    private EditText amount;
    private TextView fromButton, toButton, result, rate, source, status;
    private int from, to;

    /** 通过 View Binding 连接换算控件，恢复币种并观察汇率状态。 */
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        var binding = ActivityCurrencyBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        Toolbar toolbar = binding.currencyToolbar;
        toolbar.setNavigationOnClickListener(v -> finish());
        amount = binding.currencyAmount;
        fromButton = binding.currencyFrom;
        toButton = binding.currencyTo;
        result = binding.currencyResult;
        rate = binding.currencyRate;
        source = binding.currencySource;
        status = binding.currencyStatus;
        for (int i = 0; i < labels.length; i++) {
            String code = ExchangeRates.CODES[i];
            labels[i] = Build.VERSION.SDK_INT >= 19
                    ? code + "  " + Currency.getInstance(code).getDisplayName() : code;
        }
        model = new ViewModelProvider(this, new ViewModelProvider.AndroidViewModelFactory(getApplication()))
                .get(CurrencyViewModel.class);
        from = state == null ? 0 : state.getInt("from");
        to = state == null ? 1 : state.getInt("to", 1);
        amount.setText("100");
        fromButton.setOnClickListener(v -> chooseCurrency(true));
        toButton.setOnClickListener(v -> chooseCurrency(false));
        binding.currencySwap.setOnClickListener(v -> {
            int previous = from;
            from = to;
            to = previous;
            render();
        });
        binding.currencyRefresh.setOnClickListener(v -> model.refresh());
        amount.addTextChangedListener(new TextWatcher() {
            /** 输入前无需保存旧金额。 */
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            /** 等待输入完成后统一计算。 */
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}

            /** 每次编辑后用当前金额重新计算结果。 */
            @Override public void afterTextChanged(Editable s) { convert(); }
        });
        model.rates.observe(this, rates -> render());
        model.status.observe(this, current -> {
            binding.currencyRefresh.setEnabled(current != CurrencyViewModel.Status.LOADING);
            switch (current) {
                case LOADING -> status.setText(R.string.currency_loading);
                case READY -> status.setText("");
                case FAILED -> status.setText(model.rates.getValue() == null
                        ? R.string.currency_error : R.string.currency_cached);
            }
        });
        render();
    }

    /** 保存换算方向，金额由输入框自行恢复。 */
    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        state.putInt("from", from);
        state.putInt("to", to);
        super.onSaveInstanceState(state);
    }

    /** 选择原币种或目标币种，选中后关闭列表并立即重算。 */
    private void chooseCurrency(boolean origin) {
        new AlertDialog.Builder(this)
                .setTitle(origin ? R.string.currency_from : R.string.currency_to)
                .setSingleChoiceItems(labels, origin ? from : to, (dialog, index) -> {
                    if (origin) from = index;
                    else to = index;
                    dialog.dismiss();
                    render();
                }).show();
    }

    /** 根据当前币种显示单位汇率和数据日期，没有可用报价时隐藏相关信息。 */
    private void render() {
        fromButton.setText(labels[from]);
        toButton.setText(labels[to]);
        ExchangeRates rates = model.rates.getValue();
        if (rates != null) {
            String base = ExchangeRates.CODES[from];
            String quote = ExchangeRates.CODES[to];
            NumberFormat format = NumberFormat.getNumberInstance();
            format.setMaximumFractionDigits(8);
            rate.setText(getString(R.string.currency_rate, base,
                    format.format(rates.convert(BigDecimal.ONE, base, quote, 8)), quote));
            source.setText(getString(R.string.currency_source, rates.date));
        }
        convert();
    }

    /** 按目标币种的小数位显示换算结果，金额为空或尚未输入完整时清除上次结果。 */
    private void convert() {
        ExchangeRates rates = model.rates.getValue();
        if (rates == null && from != to) {
            result.setText(R.string.currency_blank);
            return;
        }
        char decimal = DecimalFormatSymbols.getInstance().getDecimalSeparator();
        try {
            BigDecimal value = new BigDecimal(amount.getText().toString().replace(decimal, '.'));
            String quote = ExchangeRates.CODES[to];
            int digits = Currency.getInstance(quote).getDefaultFractionDigits();
            NumberFormat format = NumberFormat.getNumberInstance();
            format.setMinimumFractionDigits(digits);
            format.setMaximumFractionDigits(digits);
            result.setText(format.format(rates == null ? value
                    : rates.convert(value, ExchangeRates.CODES[from], quote, digits)));
        } catch (NumberFormatException incomplete) {
            result.setText(R.string.currency_blank);
        }
    }
}
