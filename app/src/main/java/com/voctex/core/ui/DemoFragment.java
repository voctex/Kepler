package com.voctex.core.ui;

import android.content.Context;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

/** 为旧版示例提供统一初始化入口，视图与宿主上下文仅在视图周期内有效。 */
public abstract class DemoFragment extends Fragment {
    protected Context mContext;
    protected ViewGroup mViewGroup;

    /** 为每次显示创建新的视图树，避免重用上个宿主创建的布局。 */
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        mContext = requireContext();
        mViewGroup = (ViewGroup) inflater.inflate(getLayout(), container, false);
        initView();
        return mViewGroup;
    }

    /** 在视图销毁时解除根布局与宿主引用。 */
    @Override
    public void onDestroyView() {
        mViewGroup = null;
        mContext = null;
        super.onDestroyView();
    }

    /** 返回示例布局资源。 */
    protected abstract int getLayout();

    /** 为当前布局初始化控件和监听器。 */
    protected abstract void initView();
}
