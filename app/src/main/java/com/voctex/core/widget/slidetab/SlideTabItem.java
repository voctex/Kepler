package com.voctex.core.widget.slidetab;

import androidx.fragment.app.Fragment;

import java.io.Serializable;

/**
 * Created by voctex on 2016/07/15
 * */
public class SlideTabItem implements Serializable {


    private String text;
    private Fragment fragment;

    public String getText() {
        return text;
    }

    public void setText(String text) {
        this.text = text;
    }

    public Fragment getFragment() {
        return fragment;
    }

    public void setFragment(Fragment fragment) {
        this.fragment = fragment;
    }

}
