package com.voctex.feature.profile;

import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.DialogFragment;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;

import com.voctex.R;
import com.voctex.app.KeplerApplication;
import com.voctex.core.ui.HomeNavigation;
import com.voctex.feature.notes.NotesActivity;

import java.text.NumberFormat;

/** 个人页展示本地资料、备忘录统计和常用设置。 */
public class ProfileFragment extends Fragment {
    private static final int[] MODES = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};
    private static final int[] LABELS = {R.string.profile_system, R.string.profile_light, R.string.profile_dark};
    private ProfileViewModel stats;

    /** 创建支持滚动的个人页。 */
    public ProfileFragment() {
        super(R.layout.fragment_profile);
    }

    /** 绑定资料、跨页导航和设置，视图销毁时自动停止观察统计数据。 */
    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        stats = new ViewModelProvider(this, new ViewModelProvider.AndroidViewModelFactory(
                requireActivity().getApplication())).get(ProfileViewModel.class);
        stats.totals().observe(getViewLifecycleOwner(), totals -> {
            view.findViewById(R.id.profile_retry).setVisibility(totals == null ? View.VISIBLE : View.GONE);
            NumberFormat numbers = NumberFormat.getIntegerInstance();
            ((TextView) view.findViewById(R.id.profile_count)).setText(
                    totals == null ? "—" : numbers.format(totals.count));
            ((TextView) view.findViewById(R.id.profile_today)).setText(
                    totals == null ? "—" : numbers.format(totals.today));
            ((TextView) view.findViewById(R.id.profile_characters)).setText(
                    totals == null ? "—" : numbers.format(totals.characters));
        });
        view.findViewById(R.id.profile_retry).setOnClickListener(v -> stats.refresh());
        view.findViewById(R.id.profile_edit).setOnClickListener(v ->
                new ProfileDialog().show(getChildFragmentManager(), "profile"));
        bind(view, R.id.profile_notes, R.drawable.profile_notes, R.string.profile_notes,
                v -> startActivity(new Intent(requireContext(), NotesActivity.class)));
        bind(view, R.id.profile_calendar, R.drawable.ic_home_calendar, R.string.profile_calendar,
                v -> HomeNavigation.openCalendar(this));
        bind(view, R.id.profile_theme, R.drawable.profile_theme, R.string.profile_theme,
                v -> new ThemeDialog().show(getChildFragmentManager(), "theme"));
        bind(view, R.id.profile_about, R.drawable.profile_about, R.string.profile_about,
                v -> new AboutDialog().show(getChildFragmentManager(), "about"));
        TextView version = view.findViewById(R.id.profile_about).findViewById(R.id.profile_detail);
        version.setText(versionName());
    }

    /** 切回个人页时刷新用户资料、主题和备忘录统计。 */
    @Override
    public void onResume() {
        super.onResume();
        showProfile();
        showTheme();
        stats.refresh();
    }

    /** 为可复用的设置行填入图标、标题和点击动作。 */
    private void bind(View root, int id, int icon, int label, View.OnClickListener action) {
        View row = root.findViewById(id);
        ((ImageView) row.findViewById(R.id.profile_icon)).setImageResource(icon);
        ((TextView) row.findViewById(R.id.profile_label)).setText(label);
        row.setOnClickListener(action);
    }

    /** 返回当前应用安装包的版本名，无法读取时隐藏版本文字。 */
    private String versionName() {
        Context context = requireContext();
        try {
            return context.getPackageManager().getPackageInfo(context.getPackageName(), 0).versionName;
        } catch (PackageManager.NameNotFoundException ignored) {
            return "";
        }
    }

    /** 取得仅供本机个人资料使用的偏好文件。 */
    private SharedPreferences profile() {
        return requireContext().getSharedPreferences("profile", Context.MODE_PRIVATE);
    }

    /** 展示已保存的资料，留空的字段使用本地化默认文案。 */
    private void showProfile() {
        String name = profile().getString("name", "");
        String bio = profile().getString("bio", "");
        ((TextView) requireView().findViewById(R.id.profile_name)).setText(
                name.isEmpty() ? getString(R.string.profile_guest) : name);
        ((TextView) requireView().findViewById(R.id.profile_bio)).setText(
                bio.isEmpty() ? getString(R.string.profile_default_bio) : bio);
    }

    /** 返回当前主题在选择列表中的位置。 */
    private int selectedMode() {
        int mode = KeplerApplication.themeMode(requireContext());
        for (int i = 0; i < MODES.length; i++) {
            if (MODES[i] == mode) return i;
        }
        return 0;
    }

    /** 同步外观设置行的当前模式。 */
    private void showTheme() {
        TextView detail = requireView().findViewById(R.id.profile_theme).findViewById(R.id.profile_detail);
        detail.setText(LABELS[selectedMode()]);
    }

    public static final class ProfileDialog extends DialogFragment {
        /** 回填昵称与签名，只有保存时才写入本机偏好并刷新个人页。 */
        @NonNull
        @Override
        public Dialog onCreateDialog(Bundle state) {
            ProfileFragment page = (ProfileFragment) requireParentFragment();
            AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
            View form = View.inflate(builder.getContext(), R.layout.dialog_profile, null);
            EditText name = form.findViewById(R.id.profile_input_name);
            EditText bio = form.findViewById(R.id.profile_input_bio);
            name.setText(page.profile().getString("name", ""));
            bio.setText(page.profile().getString("bio", ""));
            return builder.setTitle(R.string.profile_edit).setView(form)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.notes_save, (dialog, which) -> {
                        page.profile().edit().putString("name", name.getText().toString().trim())
                                .putString("bio", bio.getText().toString().trim()).apply();
                        page.showProfile();
                    }).create();
        }
    }

    public static final class ThemeDialog extends DialogFragment {
        /** 选择跟随系统、浅色或深色，应用选择并更新当前行。 */
        @NonNull
        @Override
        public Dialog onCreateDialog(Bundle state) {
            ProfileFragment page = (ProfileFragment) requireParentFragment();
            String[] options = {getString(LABELS[0]), getString(LABELS[1]), getString(LABELS[2])};
            return new AlertDialog.Builder(requireContext()).setTitle(R.string.profile_theme)
                    .setSingleChoiceItems(options, page.selectedMode(), (dialog, index) -> {
                        dismiss();
                        KeplerApplication.setThemeMode(page.requireContext(), MODES[index]);
                        page.showTheme();
                    }).setNegativeButton(android.R.string.cancel, null).create();
        }
    }

    public static final class AboutDialog extends DialogFragment {
        /** 展示版本、数据存放位置与统计口径。 */
        @NonNull
        @Override
        public Dialog onCreateDialog(Bundle state) {
            ProfileFragment page = (ProfileFragment) requireParentFragment();
            return new AlertDialog.Builder(requireContext()).setTitle("Kepler " + page.versionName())
                    .setMessage(R.string.profile_info).setPositiveButton(android.R.string.ok, null).create();
        }
    }
}
