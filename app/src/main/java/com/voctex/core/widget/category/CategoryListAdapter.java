package com.voctex.core.widget.category;

import android.content.Context;

import com.voctex.core.widget.spinner.DropdownSpinner;
import com.voctex.core.widget.spinner.BaseDropdownAdapter;

import java.util.List;

/**
 * Created by voctex on 2016/07/15
 */
public class CategoryListAdapter<T> extends BaseCategoryListAdapter {

    private final List<T> mItems;

    /** 绑定分类数据，使用指定文字颜色与背景选择器。 */
    public CategoryListAdapter(Context context, List<T> items, int textColor, int backgroundSelector) {
        super(context, textColor, backgroundSelector);
        mItems = items;
    }

    @Override
    public int getCount() {
//        switch (this.currentMode) {
//            case DropdownSpinner.MODE_ALL:
                return mItems.size();
//            case DropdownSpinner.MODE_SELECT:
//                return mItems.size() - 1;
//        }
//        return mItems.size();

    }

    @Override
    public T getItem(int position) {
//        switch (this.currentMode) {
//            case DropdownSpinner.MODE_ALL:
//                return mItems.get(position);
//            case DropdownSpinner.MODE_SELECT:
//                if (position >= mSelectedIndex) {
//                    return mItems.get(position + 1);
//                } else {
//                    return mItems.get(position);
//                }
//        }

        return mItems.get(position);
    }

    @Override
    public T getItemInDataset(int position) {
        return mItems.get(position);
    }
}