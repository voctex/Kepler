package com.voctex.feature.examples.gallery.holder;

import android.view.View;
import android.widget.TextView;

import com.voctex.R;
import com.voctex.core.ui.BaseRecyclerHolder;

/** 列表布局卡片视图持有者：支持单行标题或以换行符分隔的「标题 + 摘要」。 */
public class DemoItemViewHolder extends BaseRecyclerHolder<String> {
    private final TextView titleView;
    private final TextView subtitleView;

    public DemoItemViewHolder(View itemView) {
        super(itemView);
        titleView = itemView.findViewById(R.id.holder_tablayout_ont_text);
        subtitleView = itemView.findViewById(R.id.holder_tablayout_subtitle);
    }

    @Override
    public void setData(String bean) {
        super.setData(bean);
        if (bean == null) {
            titleView.setText("");
            subtitleView.setVisibility(View.GONE);
            return;
        }
        int split = bean.indexOf('\n');
        if (split >= 0) {
            titleView.setText(bean.substring(0, split));
            String subtitle = bean.substring(split + 1).trim();
            subtitleView.setText(subtitle);
            subtitleView.setVisibility(subtitle.isEmpty() ? View.GONE : View.VISIBLE);
        } else {
            titleView.setText(bean);
            subtitleView.setText("");
            subtitleView.setVisibility(View.GONE);
        }
    }
}
