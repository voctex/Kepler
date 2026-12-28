package com.voctex.feature.examples.menu;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.recyclerview.widget.RecyclerView;

import com.voctex.R;
import com.voctex.core.ui.BaseRecyclerAdapter;
import com.voctex.core.ui.BaseRecyclerHolder;

import java.util.Collection;

/**
 * Created by mac_xihao on 17/6/30.
 */
public class FeatureMenuAdapter extends BaseRecyclerAdapter<FeatureMenuItem> {


    /** 将功能入口集合绑定到指定菜单列表。 */
    public FeatureMenuAdapter(RecyclerView recyclerView, Collection<FeatureMenuItem> datas) {
        super(recyclerView, datas);
    }

    @Override
    public void convert(BaseRecyclerHolder holder, FeatureMenuItem item, int position, boolean isScrolling) {
        holder.setData(item);
    }

    @Override
    public BaseRecyclerHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        return new FeatureMenuViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_feature_menu,parent,false));
    }
}
