package com.voctex.feature.examples.gallery.view;

import android.os.Bundle;

import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.RecyclerView;
import androidx.recyclerview.widget.StaggeredGridLayoutManager;

import com.google.android.material.snackbar.Snackbar;
import com.voctex.R;
import com.voctex.feature.examples.gallery.adapter.DemoListAdapter;

import java.util.ArrayList;
import java.util.List;

/** 双列不定高瀑布流布局示例。 */
public class StaggeredListFragment extends PalettePageFragment {
    @Override
    protected int getLayout() {
        return R.layout.uif_tablayout_thr_main;
    }

    @Override
    protected void initView() {
        RecyclerView recyclerView = mViewGroup.findViewById(R.id.tablayout3_recyclerview);
        recyclerView.setHasFixedSize(true);
        recyclerView.setItemAnimator(new DefaultItemAnimator());

        StaggeredGridLayoutManager layout = new StaggeredGridLayoutManager(2, StaggeredGridLayoutManager.VERTICAL);
        layout.setGapStrategy(StaggeredGridLayoutManager.GAP_HANDLING_NONE);
        recyclerView.setLayoutManager(layout);

        List<String> items = new ArrayList<>();
        String shortDesc = getString(R.string.gallery_staggered_short);
        String longDesc = getString(R.string.gallery_staggered_long);
        for (int i = 1; i <= 18; i++) {
            String desc = (i % 3 == 1 || i % 2 == 0) ? longDesc : shortDesc;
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

    public static StaggeredListFragment newInstance() {
        StaggeredListFragment f = new StaggeredListFragment();
        f.setArguments(new Bundle());
        return f;
    }
}
