package com.voctex.feature.examples.menu;

import android.view.View;
import android.widget.TextView;

import com.voctex.R;
import com.voctex.core.ui.BaseRecyclerAdapter;
import com.voctex.core.ui.BaseRecyclerHolder;

/**
 * Created by mac_xihao on 17/6/30.
 */
public class FeatureMenuViewHolder extends BaseRecyclerHolder<FeatureMenuItem> {

    private final TextView titleView;

    /** 从菜单项根视图取得功能标题控件。 */
    public FeatureMenuViewHolder(View itemView) {
        super(itemView);
        titleView = ((TextView) itemView.findViewById(R.id.holder_first_title));
    }

    @Override
    public void setData(FeatureMenuItem bean) {
        super.setData(bean);
        titleView.setText(bean.getTitle());
    }
}
