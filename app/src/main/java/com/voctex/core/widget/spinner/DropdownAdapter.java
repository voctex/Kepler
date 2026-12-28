package com.voctex.core.widget.spinner;

import android.content.Context;

import java.util.List;
/**
 * Created by voctex on 2016/07/15
 */
public class DropdownAdapter<T> extends BaseDropdownAdapter {

    private final List<T> mItems;
    private int currentMode;

    /** 按当前显示模式绑定下拉数据和选项样式。 */
    public DropdownAdapter(Context context, int currentMode, List<T> items, int textColor, int backgroundSelector) {
        super(context, textColor, backgroundSelector);
        this.currentMode = currentMode;
        mItems = items;
    }

    @Override
    public int getCount() {
        switch (this.currentMode) {
            case DropdownSpinner.MODE_ALL:
                return mItems.size();
            case DropdownSpinner.MODE_SELECT:
                return mItems.size() - 1;
        }
        return mItems.size();

    }

    @Override
    public T getItem(int position) {
        switch (this.currentMode) {
            case DropdownSpinner.MODE_ALL:
                return mItems.get(position);
            case DropdownSpinner.MODE_SELECT:
                if (position >= mSelectedIndex) {
                    return mItems.get(position + 1);
                } else {
                    return mItems.get(position);
                }
        }

        return mItems.get(position);
    }

    @Override
    public T getItemInDataset(int position) {
        return mItems.get(position);
    }
}