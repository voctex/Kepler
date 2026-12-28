package com.voctex.feature.examples.menu;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.voctex.R;
import com.voctex.core.widget.KeplerToolbar;

/** 承载原推荐页的轮播和功能列表。 */
public final class MoreFeaturesActivity extends AppCompatActivity {
    /** 设置返回工具栏，由布局中的 Fragment 容器创建或恢复旧版推荐内容。 */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_more_features);
        KeplerToolbar toolbar = findViewById(R.id.include_toolbar);
        toolbar.setTitle(R.string.more_features);
        toolbar.setNavigationContentDescription(R.string.notes_back);
    }
}
