package com.voctex.feature.examples.tabs;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.voctex.R;
import com.voctex.core.ui.DemoFragment;
import com.voctex.core.widget.slidetab.SlideTabView;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** SlideTabView 分页内容：按维度展示卡片列表并响应顶部标签的升序/降序切换。 */
public class SlidePageFragment extends DemoFragment {
    private static final String ARG_INDEX = "key";
    private int orderStatus = SlideTabView.OnOrderChangeListener.ORDER_STATUS_ASC;
    private TextView summaryView;
    private LinearLayout listContainer;

    public static SlidePageFragment newInstance(int index) {
        SlidePageFragment fragment = new SlidePageFragment();
        Bundle args = new Bundle();
        args.putInt(ARG_INDEX, index);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    protected int getLayout() {
        return R.layout.uif_text_main;
    }

    @Override
    protected void initView() {
        summaryView = mViewGroup.findViewById(R.id.uif_text_view);
        listContainer = mViewGroup.findViewById(R.id.slide_page_list);
        renderItems();
    }

    /** 响应顶部标签升降序切换并实时重排卡片。 */
    public void setOrderStatus(int status) {
        this.orderStatus = status;
        if (listContainer != null) {
            renderItems();
        }
    }

    private void renderItems() {
        int tabIndex = getArguments() != null ? getArguments().getInt(ARG_INDEX, 0) : 0;
        String tabName = tabName(tabIndex);
        String orderLabel = switch (orderStatus) {
            case SlideTabView.OnOrderChangeListener.ORDER_STATUS_DESC -> getString(R.string.slidetab_order_desc);
            case SlideTabView.OnOrderChangeListener.ORDER_STATUS_ASC -> getString(R.string.slidetab_order_asc);
            default -> getString(R.string.slidetab_order_default);
        };
        summaryView.setText(getString(R.string.slidetab_status_summary, tabName, orderLabel));

        List<Row> rows = sampleRows(tabIndex);
        if (orderStatus == SlideTabView.OnOrderChangeListener.ORDER_STATUS_DESC) {
            Collections.reverse(rows);
        }

        listContainer.removeAllViews();
        LayoutInflater inflater = LayoutInflater.from(mContext);
        for (Row row : rows) {
            View card = inflater.inflate(R.layout.item_slide_card, listContainer, false);
            ((TextView) card.findViewById(R.id.slide_card_title)).setText(row.title);
            ((TextView) card.findViewById(R.id.slide_card_subtitle)).setText(row.subtitle);
            ((TextView) card.findViewById(R.id.slide_card_metric)).setText(row.metric);
            listContainer.addView(card);
        }
    }

    private String tabName(int index) {
        return getString(switch (index) {
            case 0 -> R.string.slidetab_tab_distance;
            case 1 -> R.string.slidetab_tab_price;
            case 2 -> R.string.slidetab_tab_popular;
            default -> R.string.slidetab_tab_rating;
        });
    }

    private static List<Row> sampleRows(int index) {
        List<Row> rows = new ArrayList<>();
        switch (index) {
            case 0 -> {
                rows.add(new Row("Kepler Station A", "Observatory Plaza · 3 min walk", "0.4 km"));
                rows.add(new Row("Orion Coffee Lab", "North Avenue · 8 min walk", "0.9 km"));
                rows.add(new Row("Lyra Bookshop", "Riverside Park · 12 min", "1.6 km"));
                rows.add(new Row("Vega Tech Hub", "Innovation Lane · 15 min", "2.3 km"));
                rows.add(new Row("Cygnus Botanical Hall", "East Garden · 22 min", "3.8 km"));
            }
            case 1 -> {
                rows.add(new Row("Express Metro Pass", "Single ride · City center", "¥ 4"));
                rows.add(new Row("Shared Bike Day Card", "Unlimited 24h rides", "¥ 12"));
                rows.add(new Row("Shuttle Airport Line", "Direct terminal transfer", "¥ 28"));
                rows.add(new Row("Intercity Rail Seat", "Second class · 45 min", "¥ 56"));
                rows.add(new Row("Private Car Charter", "Comfort sedan · Full trip", "¥ 128"));
            }
            case 2 -> {
                rows.add(new Row("Starlight Exhibition", "Trending in Design", "64°"));
                rows.add(new Row("Night Market Walk", "Weekend top pick", "73°"));
                rows.add(new Row("Acoustic Live House", "High bookings today", "82°"));
                rows.add(new Row("Planetarium Dome Show", "Almost sold out", "91°"));
                rows.add(new Row("Kepler Rooftop View", "Most visited this week", "98°"));
            }
            default -> {
                rows.add(new Row("Harbor Café", "124 reviews · Quiet corner", "4.3 ★"));
                rows.add(new Row("Cedar Studio", "210 reviews · Great lighting", "4.5 ★"));
                rows.add(new Row("Aurora Bakery", "380 reviews · Fresh daily", "4.7 ★"));
                rows.add(new Row("Nebula Cinema", "512 reviews · IMAX laser", "4.8 ★"));
                rows.add(new Row("Solstice Library", "890 reviews · Top rated", "4.9 ★"));
            }
        }
        return rows;
    }

    private static final class Row {
        final String title;
        final String subtitle;
        final String metric;

        Row(String title, String subtitle, String metric) {
            this.title = title;
            this.subtitle = subtitle;
            this.metric = metric;
        }
    }
}
