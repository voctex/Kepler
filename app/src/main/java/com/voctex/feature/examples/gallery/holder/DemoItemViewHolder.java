package com.voctex.feature.examples.gallery.holder;

import android.view.View;
import android.widget.TextView;

import com.voctex.R;
import com.voctex.core.ui.BaseRecyclerHolder;

/**
 * Created by mac_xihao on 17/6/28.
 */
public class DemoItemViewHolder extends BaseRecyclerHolder<String> {

    private final TextView textView;

    /** 从列表项根视图绑定示例控件。 */
    public DemoItemViewHolder(View itemView) {
        super(itemView);

        textView = ((TextView) itemView.findViewById(R.id.holder_tablayout_ont_text));

    }

    @Override
    public void setData(String bean) {
        super.setData(bean);

        textView.setText(bean);
    }
}
