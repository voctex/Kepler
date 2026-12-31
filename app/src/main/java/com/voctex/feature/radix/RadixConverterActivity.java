package com.voctex.feature.radix;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import com.voctex.R;
import com.voctex.databinding.ActivityRadixConverterBinding;
import com.voctex.databinding.ItemRadixResultBinding;
import com.voctex.feature.radix.RadixConverter.ConversionException;
import com.voctex.feature.radix.RadixConverter.Mode;
import com.voctex.feature.radix.RadixConverter.NumberResult;
import com.voctex.feature.radix.RadixConverter.TextFormat;
import com.voctex.feature.radix.RadixConverter.TextResult;

/** 进制转换页：支持 16 进制转 ASCII/UTF-8 字符串、多进制字节互转，以及 2–36 进制大整数互转。 */
public final class RadixConverterActivity extends AppCompatActivity {
    private static final String STATE_MODE = "mode";
    private static final String STATE_TEXT_FORMAT = "text_format";
    private static final String STATE_SOURCE_RADIX = "source_radix";
    private static final String STATE_CUSTOM_RADIX = "custom_radix";
    private static final String STATE_TEXT_DRAFT = "text_draft";
    private static final String STATE_NUMBER_DRAFT = "number_draft";

    private static final String DEFAULT_TEXT_SAMPLE = "48 65 6C 6C 6F";
    private static final String DEFAULT_NUMBER_SAMPLE = "255";

    private static final TextFormat[] TEXT_FORMATS = TextFormat.values();

    private ActivityRadixConverterBinding binding;
    private Mode mode = Mode.TEXT;
    private TextFormat textFormat = TextFormat.HEX;
    private int sourceRadix = 10;
    private int customTargetRadix = 36;
    private String textDraft = DEFAULT_TEXT_SAMPLE;
    private String numberDraft = DEFAULT_NUMBER_SAMPLE;
    private boolean updatingInput;

    @Override
    protected void onCreate(@Nullable Bundle state) {
        super.onCreate(state);
        binding = ActivityRadixConverterBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.radixToolbar.setNavigationOnClickListener(v -> finish());

        if (state != null) {
            mode = Mode.values()[state.getInt(STATE_MODE, Mode.TEXT.ordinal())];
            textFormat = TEXT_FORMATS[state.getInt(STATE_TEXT_FORMAT, TextFormat.HEX.ordinal())];
            sourceRadix = clampRadix(state.getInt(STATE_SOURCE_RADIX, 10));
            customTargetRadix = clampRadix(state.getInt(STATE_CUSTOM_RADIX, 36));
            textDraft = state.getString(STATE_TEXT_DRAFT, DEFAULT_TEXT_SAMPLE);
            numberDraft = state.getString(STATE_NUMBER_DRAFT, DEFAULT_NUMBER_SAMPLE);
        }

        setupResultHeaders();
        binding.radixModeText.setOnClickListener(v -> switchMode(Mode.TEXT));
        binding.radixModeNumber.setOnClickListener(v -> switchMode(Mode.NUMBER));
        binding.radixSourcePicker.setOnClickListener(v -> chooseSource());
        binding.radixClear.setOnClickListener(v -> {
            binding.radixInput.setText("");
            saveActiveDraft("");
            render();
        });
        binding.radixInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                if (updatingInput) {
                    return;
                }
                saveActiveDraft(s.toString());
                convert();
            }
        });

        applyInputText(activeDraft());
        render();
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle state) {
        saveActiveDraft(binding.radixInput.getText().toString());
        state.putInt(STATE_MODE, mode.ordinal());
        state.putInt(STATE_TEXT_FORMAT, textFormat.ordinal());
        state.putInt(STATE_SOURCE_RADIX, sourceRadix);
        state.putInt(STATE_CUSTOM_RADIX, customTargetRadix);
        state.putString(STATE_TEXT_DRAFT, textDraft);
        state.putString(STATE_NUMBER_DRAFT, numberDraft);
        super.onSaveInstanceState(state);
    }

    /** 初始化静态结果卡片标题和自定义进制切换按钮。 */
    private void setupResultHeaders() {
        binding.resultAscii.resultLabel.setText(R.string.radix_label_ascii);
        binding.resultUtf8.resultLabel.setText(R.string.radix_label_utf8);
        binding.resultHexSpaced.resultLabel.setText(R.string.radix_label_hex_spaced);
        binding.resultHexCompact.resultLabel.setText(R.string.radix_label_hex_compact);
        binding.resultBinaryBytes.resultLabel.setText(R.string.radix_label_binary_bytes);
        binding.resultDecimalBytes.resultLabel.setText(R.string.radix_label_decimal_bytes);
        binding.resultOctalBytes.resultLabel.setText(R.string.radix_label_octal_bytes);

        binding.resultNumBin.resultLabel.setText(R.string.radix_label_bin);
        binding.resultNumOct.resultLabel.setText(R.string.radix_label_oct);
        binding.resultNumDec.resultLabel.setText(R.string.radix_label_dec);
        binding.resultNumHex.resultLabel.setText(R.string.radix_label_hex);
        binding.resultNumAscii.resultLabel.setText(R.string.radix_label_ascii_preview);

        binding.resultNumCustom.resultAction.setVisibility(View.VISIBLE);
        binding.resultNumCustom.resultAction.setText(R.string.radix_change_base);
        binding.resultNumCustom.resultAction.setOnClickListener(v -> chooseRadix(false));
    }

    /** 在「Hex / 文本」与「数值进制」模式间切换，同时保留各自输入草稿。 */
    private void switchMode(@NonNull Mode target) {
        if (mode == target) {
            return;
        }
        saveActiveDraft(binding.radixInput.getText().toString());
        mode = target;
        applyInputText(activeDraft());
        render();
    }

    /** 弹出输入格式或输入进制选择对话框。 */
    private void chooseSource() {
        if (mode == Mode.TEXT) {
            String[] labels = new String[TEXT_FORMATS.length];
            for (int i = 0; i < TEXT_FORMATS.length; i++) {
                labels[i] = textFormatLabel(TEXT_FORMATS[i]);
            }
            new AlertDialog.Builder(this)
                    .setTitle(R.string.radix_choose_format)
                    .setSingleChoiceItems(labels, textFormat.ordinal(), (dialog, index) -> {
                        textFormat = TEXT_FORMATS[index];
                        dialog.dismiss();
                        render();
                    }).show();
        } else {
            chooseRadix(true);
        }
    }

    /** 选择 2–36 进制作为原进制或自定义输出进制。 */
    private void chooseRadix(boolean isSource) {
        int count = RadixConverter.MAX_RADIX - RadixConverter.MIN_RADIX + 1;
        String[] labels = new String[count];
        for (int i = 0; i < count; i++) {
            labels[i] = radixLabel(RadixConverter.MIN_RADIX + i);
        }
        int selected = (isSource ? sourceRadix : customTargetRadix) - RadixConverter.MIN_RADIX;
        new AlertDialog.Builder(this)
                .setTitle(isSource ? R.string.radix_choose_source_base : R.string.radix_choose_target_base)
                .setSingleChoiceItems(labels, selected, (dialog, index) -> {
                    int chosen = RadixConverter.MIN_RADIX + index;
                    if (isSource) {
                        sourceRadix = chosen;
                    } else {
                        customTargetRadix = chosen;
                    }
                    dialog.dismiss();
                    render();
                }).show();
    }

    /** 根据当前模式更新顶部切换态、输入框提示和结果区可见性，然后刷新结果。 */
    private void render() {
        int activeColor = ContextCompat.getColor(this, R.color.home_active);
        int mutedColor = ContextCompat.getColor(this, R.color.home_muted);
        boolean isTextMode = mode == Mode.TEXT;

        if (isTextMode) {
            binding.radixModeText.setBackgroundResource(R.drawable.radix_segment_active);
            binding.radixModeText.setTextColor(activeColor);
            binding.radixModeNumber.setBackgroundColor(Color.TRANSPARENT);
            binding.radixModeNumber.setTextColor(mutedColor);
        } else {
            binding.radixModeNumber.setBackgroundResource(R.drawable.radix_segment_active);
            binding.radixModeNumber.setTextColor(activeColor);
            binding.radixModeText.setBackgroundColor(Color.TRANSPARENT);
            binding.radixModeText.setTextColor(mutedColor);
        }

        binding.radixSourceLabel.setText(isTextMode
                ? R.string.radix_source_format : R.string.radix_source_base);
        binding.radixSourcePicker.setText(isTextMode
                ? textFormatLabel(textFormat) : radixLabel(sourceRadix));
        binding.radixInput.setHint(isTextMode
                ? textFormatHint(textFormat) : getString(R.string.radix_hint_number, sourceRadix));

        binding.radixTextResults.setVisibility(isTextMode ? View.VISIBLE : View.GONE);
        binding.radixNumberResults.setVisibility(isTextMode ? View.GONE : View.VISIBLE);
        binding.resultNumCustom.resultLabel.setText(getString(R.string.radix_label_custom, customTargetRadix));

        convert();
    }

    /** 按当前输入即时计算并渲染所有结果卡片或错误提示。 */
    private void convert() {
        String input = binding.radixInput.getText().toString();
        if (mode == Mode.TEXT) {
            convertTextMode(input);
        } else {
            convertNumberMode(input);
        }
    }

    private void convertTextMode(@NonNull String input) {
        if (input.isEmpty() || (textFormat != TextFormat.UTF8_STRING
                && textFormat != TextFormat.ASCII && input.trim().isEmpty())) {
            setStatus("", false);
            clearTextResults();
            return;
        }
        try {
            TextResult result = RadixConverter.convertText(input, textFormat);
            setStatus(getString(R.string.radix_status_bytes, result.bytes.length), false);
            bindResult(binding.resultAscii, result.ascii,
                    result.pureAscii ? null : getString(R.string.radix_note_non_ascii));
            bindResult(binding.resultUtf8, result.utf8,
                    result.validUtf8 ? null : getString(R.string.radix_note_invalid_utf8));
            bindResult(binding.resultHexSpaced, result.hexSpaced, null);
            bindResult(binding.resultHexCompact, result.hexCompact, null);
            bindResult(binding.resultBinaryBytes, result.binaryBytes, null);
            bindResult(binding.resultDecimalBytes, result.decimalBytes, null);
            bindResult(binding.resultOctalBytes, result.octalBytes, null);
        } catch (ConversionException error) {
            setStatus(errorMessage(error.code), true);
            clearTextResults();
        }
    }

    private void convertNumberMode(@NonNull String input) {
        if (input.trim().isEmpty()) {
            setStatus("", false);
            clearNumberResults();
            return;
        }
        try {
            NumberResult result = RadixConverter.convertNumber(input, sourceRadix, customTargetRadix);
            setStatus(getString(R.string.radix_status_number, sourceRadix), false);
            bindResult(binding.resultNumBin, result.binary, null);
            bindResult(binding.resultNumOct, result.octal, null);
            bindResult(binding.resultNumDec, result.decimal, null);
            bindResult(binding.resultNumHex, result.hex, null);
            bindResult(binding.resultNumCustom, result.custom, null);
            bindResult(binding.resultNumAscii, result.asciiPreview, null);
        } catch (ConversionException error) {
            setStatus(errorMessage(error.code), true);
            clearNumberResults();
        }
    }

    private void clearTextResults() {
        bindResult(binding.resultAscii, "", null);
        bindResult(binding.resultUtf8, "", null);
        bindResult(binding.resultHexSpaced, "", null);
        bindResult(binding.resultHexCompact, "", null);
        bindResult(binding.resultBinaryBytes, "", null);
        bindResult(binding.resultDecimalBytes, "", null);
        bindResult(binding.resultOctalBytes, "", null);
    }

    private void clearNumberResults() {
        bindResult(binding.resultNumBin, "", null);
        bindResult(binding.resultNumOct, "", null);
        bindResult(binding.resultNumDec, "", null);
        bindResult(binding.resultNumHex, "", null);
        bindResult(binding.resultNumCustom, "", null);
        bindResult(binding.resultNumAscii, "", null);
    }

    /** 绑定单条结果卡片的值、附加说明以及一键复制行为。 */
    private void bindResult(@NonNull ItemRadixResultBinding row, @NonNull String value,
                            @Nullable String note) {
        boolean hasValue = !value.isEmpty();
        row.resultValue.setText(hasValue ? value : getString(R.string.radix_blank));
        if (note != null && !note.isEmpty()) {
            row.resultNote.setText(note);
            row.resultNote.setVisibility(View.VISIBLE);
        } else {
            row.resultNote.setText("");
            row.resultNote.setVisibility(View.GONE);
        }
        row.resultCopy.setEnabled(hasValue);
        row.resultCopy.setAlpha(hasValue ? 1f : 0.38f);
        row.resultCopy.setOnClickListener(hasValue
                ? v -> copyText(row.resultLabel.getText().toString(), value)
                : null);
    }

    private void copyText(@NonNull String label, @NonNull String value) {
        ClipboardManager clipboard = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (clipboard != null) {
            clipboard.setPrimaryClip(ClipData.newPlainText(label, value));
            Toast.makeText(this, R.string.radix_copied, Toast.LENGTH_SHORT).show();
        }
    }

    private void setStatus(@NonNull String text, boolean error) {
        binding.radixStatus.setText(text);
        binding.radixStatus.setTextColor(ContextCompat.getColor(this,
                error ? R.color.notes_danger : R.color.home_muted));
    }

    private void applyInputText(@NonNull String text) {
        updatingInput = true;
        binding.radixInput.setText(text);
        binding.radixInput.setSelection(text.length());
        updatingInput = false;
    }

    @NonNull
    private String activeDraft() {
        return mode == Mode.TEXT ? textDraft : numberDraft;
    }

    private void saveActiveDraft(@NonNull String draft) {
        if (mode == Mode.TEXT) {
            textDraft = draft;
        } else {
            numberDraft = draft;
        }
    }

    @NonNull
    private String textFormatLabel(@NonNull TextFormat format) {
        return getString(switch (format) {
            case HEX -> R.string.radix_fmt_hex;
            case UTF8_STRING -> R.string.radix_fmt_utf8;
            case ASCII -> R.string.radix_fmt_ascii;
            case BINARY_BYTES -> R.string.radix_fmt_binary;
            case DECIMAL_BYTES -> R.string.radix_fmt_decimal;
            case OCTAL_BYTES -> R.string.radix_fmt_octal;
        });
    }

    @NonNull
    private String textFormatHint(@NonNull TextFormat format) {
        return getString(switch (format) {
            case HEX -> R.string.radix_hint_hex;
            case UTF8_STRING -> R.string.radix_hint_utf8;
            case ASCII -> R.string.radix_hint_ascii;
            case BINARY_BYTES -> R.string.radix_hint_binary;
            case DECIMAL_BYTES -> R.string.radix_hint_decimal;
            case OCTAL_BYTES -> R.string.radix_hint_octal;
        });
    }

    @NonNull
    private String radixLabel(int radix) {
        return switch (radix) {
            case 2 -> getString(R.string.radix_base_option_named, 2, getString(R.string.radix_name_bin));
            case 8 -> getString(R.string.radix_base_option_named, 8, getString(R.string.radix_name_oct));
            case 10 -> getString(R.string.radix_base_option_named, 10, getString(R.string.radix_name_dec));
            case 16 -> getString(R.string.radix_base_option_named, 16, getString(R.string.radix_name_hex));
            default -> getString(R.string.radix_base_option, radix);
        };
    }

    @NonNull
    private String errorMessage(@NonNull RadixConverter.ErrorCode code) {
        return switch (code) {
            case INVALID_NUMBER, INVALID_RADIX -> getString(R.string.radix_err_number, sourceRadix);
            case INVALID_HEX -> getString(R.string.radix_err_hex);
            case ODD_HEX_LENGTH -> getString(R.string.radix_err_hex_odd);
            case NON_ASCII_INPUT -> getString(R.string.radix_err_non_ascii);
            case INVALID_BINARY_BYTES -> getString(R.string.radix_err_binary);
            case INVALID_DECIMAL_BYTES -> getString(R.string.radix_err_decimal);
            case INVALID_OCTAL_BYTES -> getString(R.string.radix_err_octal);
        };
    }

    private static int clampRadix(int radix) {
        return Math.max(RadixConverter.MIN_RADIX, Math.min(RadixConverter.MAX_RADIX, radix));
    }
}
