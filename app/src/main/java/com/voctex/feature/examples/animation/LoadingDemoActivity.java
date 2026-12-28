package com.voctex.feature.examples.animation;

import android.os.Bundle;
import android.view.View;

import com.voctex.core.ui.DemoActivity;
import com.voctex.core.util.ToastUtils;
import com.voctex.databinding.ActivityLoadingDemoBinding;

/** 从加载中切换到空状态的示例。 */
public class LoadingDemoActivity extends DemoActivity {
    private ActivityLoadingDemoBinding binding;
    private final Runnable showEmpty = () -> {
        binding.featureProgress.setVisibility(View.GONE);
        binding.featureEmpty.setVisibility(View.VISIBLE);
    };

    /** 绑定示例并在六秒后显示空状态。 */
    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityLoadingDemoBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.contentLayout.setOnClickListener(v -> ToastUtils.s(this, "恭喜你，可以点击到我"));
        binding.contentLayout.postDelayed(showEmpty, 6000);
    }

    /** 移除尚未执行的回调，避免销毁后更新视图。 */
    @Override
    protected void onDestroy() {
        binding.contentLayout.removeCallbacks(showEmpty);
        super.onDestroy();
    }
}
