package com.voctex.feature.examples.tabs;

import android.widget.TextView;

import com.voctex.R;
import com.voctex.core.ui.DemoFragment;

/**
 * Created by mac_xihao on 17/5/6.
 * test
 */
public class SlidePageFragment extends DemoFragment {
    @Override
    protected int getLayout() {
        return R.layout.uif_text_main;
    }

    @Override
    protected void initView() {
        ((TextView) mViewGroup.findViewById(R.id.uif_text_view)).setText("position:"+getArguments().getInt("key",0));
    }
}
