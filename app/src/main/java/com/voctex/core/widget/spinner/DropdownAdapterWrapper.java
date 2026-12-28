package com.voctex.core.widget.spinner;

import android.content.Context;
import android.widget.ListAdapter;

/**
 * Created by voctex on 2016/07/15
 */
public class DropdownAdapterWrapper extends BaseDropdownAdapter {

    private final ListAdapter mBaseAdapter;
    private int currentMode;

    /** 为传入的列表适配器应用下拉显示模式和选项样式。 */
    public DropdownAdapterWrapper(Context context, int currentMode, ListAdapter toWrap, int textColor, int backgroundSelector) {
        super(context, textColor, backgroundSelector);
        this.currentMode = currentMode;
        mBaseAdapter = toWrap;
    }

    @Override
    public int getCount() {

        switch (this.currentMode) {
            case DropdownSpinner.MODE_ALL:
                return mBaseAdapter.getCount();
            case DropdownSpinner.MODE_SELECT:
                return mBaseAdapter.getCount() - 1;
        }
        return mBaseAdapter.getCount();
    }

    @Override
    public Object getItem(int position) {

        switch (this.currentMode) {
            case DropdownSpinner.MODE_ALL:
                return mBaseAdapter.getItem(position);
            case DropdownSpinner.MODE_SELECT:
                if (position >= mSelectedIndex) {
                    return mBaseAdapter.getItem(position + 1);
                } else {
                    return mBaseAdapter.getItem(position);
                }
        }
        return mBaseAdapter.getItem(position);
    }

    @Override
    public Object getItemInDataset(int position) {
        return mBaseAdapter.getItem(position);
    }
}