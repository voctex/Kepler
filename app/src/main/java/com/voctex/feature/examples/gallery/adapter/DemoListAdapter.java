package com.voctex.feature.examples.gallery.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

import com.voctex.R;
import com.voctex.core.ui.BaseRecyclerAdapter;
import com.voctex.core.ui.BaseRecyclerHolder;
import com.voctex.feature.examples.gallery.holder.DemoItemViewHolder;

import java.util.Collection;

/**
 * Created by mac_xihao on 17/6/28.
 */
public class DemoListAdapter extends BaseRecyclerAdapter<String> {

    /** 将示例文本集合绑定到指定列表。 */
    public DemoListAdapter(RecyclerView recyclerView, Collection<String> datas) {
        super(recyclerView, datas);
    }

    @Override
    public void convert(BaseRecyclerHolder holder, String item, int position, boolean isScrolling) {
        holder.setData(item);
    }

    @Override
    public BaseRecyclerHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        return new DemoItemViewHolder(
                LayoutInflater.from(parent.getContext()).inflate(R.layout.holder_tablayout_one, parent, false));
    }
}
