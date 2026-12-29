package com.voctex.feature.profile;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.TextView;

import com.voctex.R;

/** 个人页和侧边栏共用的本地资料，编辑时保留空值，展示时补全默认文案。 */
public final class ProfilePreferences {
    private final SharedPreferences preferences;

    /** 打开现有的本机资料文件，沿用原有的昵称和签名。 */
    public ProfilePreferences(Context context) {
        preferences = context.getSharedPreferences("profile", Context.MODE_PRIVATE);
    }

    /** 将当前资料显示在指定的昵称和签名控件中。 */
    public void display(TextView name, TextView bio) {
        String nickname = preferences.getString("name", "");
        String signature = preferences.getString("bio", "");
        if (nickname.isEmpty()) name.setText(R.string.profile_guest);
        else name.setText(nickname);
        if (signature.isEmpty()) bio.setText(R.string.profile_default_bio);
        else bio.setText(signature);
    }

    /** 回填编辑框，避免把默认提示当作用户输入。 */
    void fillEditor(TextView name, TextView bio) {
        name.setText(preferences.getString("name", ""));
        bio.setText(preferences.getString("bio", ""));
    }

    /** 去掉首尾空白后同时保存昵称和签名。 */
    void save(String name, String bio) {
        preferences.edit().putString("name", name.trim()).putString("bio", bio.trim()).apply();
    }
}
