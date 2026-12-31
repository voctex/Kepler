package com.voctex.feature.examples.gallery.view;

import android.os.Bundle;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.snackbar.Snackbar;
import com.voctex.R;
import com.voctex.feature.examples.gallery.adapter.DemoListAdapter;

import java.util.ArrayList;
import java.util.List;

/** 双列等宽网格布局示例。 */
public class GridListFragment extends PalettePageFragment {
    @Override
    protected int getLayout() {
        return R.layout.uif_tablayout_two_main;
    }

    @Override
    protected void initView() {
        RecyclerView recyclerView = mViewGroup.findViewById(R.id.tablayout2_recyclerview);
        recyclerView.setHasFixedSize(true);
        recyclerView.setItemAnimator(new DefaultItemAnimator());
        recyclerView.setLayoutManager(new GridLayoutManager(mContext, 2, GridLayoutManager.VERTICAL, false));

        List<String> items = new ArrayList<>();
        String desc = getString(R.string.gallery_grid_desc);
        for (int i = 1; i <= 18; i++) {
            items.add(getString(R.string.gallery_item_title, i) + "\n" + desc);
        }

        DemoListAdapter adapter = new DemoListAdapter(recyclerView, items);
        adapter.setOnItemClickListener((view, data, position) -> {
            String text = String.valueOf(data);
            String title = text.contains("\n") ? text.substring(0, text.indexOf('\n')) : text;
            Snackbar.make(recyclerView, getString(R.string.gallery_item_clicked, title), Snackbar.LENGTH_SHORT).show();
        });
        recyclerView.setAdapter(adapter);
    }

    public static GridListFragment newInstance() {
        GridListFragment f = new GridListFragment();
        f.setArguments(new Bundle());
        return f;
    }
}
