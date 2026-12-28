package com.voctex.feature.examples.tabs;

import android.os.Bundle;

import androidx.fragment.app.Fragment;

import com.voctex.R;
import com.voctex.core.ui.DemoActivity;
import com.voctex.core.widget.slidetab.SlideTabItem;
import com.voctex.core.widget.slidetab.SlideTabView;

import java.util.ArrayList;
import java.util.List;

public class SlidingTabsActivity extends DemoActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sliding_tabs);

        initView();
    }



    private SlidePageFragment text1=new SlidePageFragment();
    private SlidePageFragment text2=new SlidePageFragment();
    private SlidePageFragment text3=new SlidePageFragment();
    private SlidePageFragment text4=new SlidePageFragment();

    private Fragment[] fragments = {text1, text2, text3,text4};

    private void initView(){

        SlideTabView slideTabView= (SlideTabView) findViewById(R.id.show_slidetab);

        List<SlideTabItem> fragmentList = new ArrayList<>();
        String[] titleTexts = new String[]{"距离", "资费", "当前", "第四"};
        for (int i = 0; i < titleTexts.length; i++) {
            Bundle mBundle = new Bundle();
            mBundle.putInt("key",i);
            fragments[i].setArguments(mBundle);// 传不同值代表不同类型显示不同片段
            SlideTabItem fragTextBean = new SlideTabItem();
            fragTextBean.setText(titleTexts[i]);
            fragTextBean.setFragment(fragments[i]);
            fragmentList.add(fragTextBean);
        }
        slideTabView.initAll(fragmentList, getSupportFragmentManager());
        slideTabView.setTopLayoutHeight(40);
        slideTabView.setTitleTextSize(16);
        slideTabView.setLineColor(0xff1cadf7);
        slideTabView.setSeleteTextColor(0xff1cadf7);
        slideTabView.setCanSlideForTabLine(true);


    }


}
