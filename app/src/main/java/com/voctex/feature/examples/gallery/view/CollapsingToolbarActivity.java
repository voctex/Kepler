package com.voctex.feature.examples.gallery.view;

import android.graphics.Color;
import android.graphics.PorterDuff;
import android.graphics.drawable.Drawable;
import android.os.Bundle;
import android.view.View;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.OnApplyWindowInsetsListener;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.android.material.appbar.CollapsingToolbarLayout;
import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.voctex.R;
import com.voctex.core.ui.DemoActivity;
import com.voctex.core.util.ToastUtils;
import com.voctex.core.widget.KeplerToolbar;

/**
 * Created by mac_xihao on 17/6/28.
 * 可伸缩的toolbar界面
 */
public class CollapsingToolbarActivity extends DemoActivity {

    private WebView mWebView;

    /** 初始化折叠页面并统一处理网页历史与系统返回。 */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_collapsing_toolbar);
        initView();
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            /** 优先回到上一个网页，没有历史记录时退出示例。 */
            @Override public void handleOnBackPressed() {
                if (mWebView.canGoBack()) mWebView.goBack();
                else finish();
            }
        });
    }

    /** 初始化折叠工具栏和加载 HTTPS 页面的 WebView。 */
    private void initView(){
        KeplerToolbar toolbar= ((KeplerToolbar) findViewById(R.id.collapsing_toolbar));
        toolbar.setNavigationIcon(R.mipmap.ic_launcher);
        setSupportActionBar(toolbar);
        getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        toolbar.setNavigationOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());

        //使用CollapsingToolbarLayout必须把title设置到CollapsingToolbarLayout上，设置到Toolbar上则不会显示
        CollapsingToolbarLayout mCollapsingToolbarLayout = (CollapsingToolbarLayout) findViewById(R.id.collapsing_toolbar_layout);
        mCollapsingToolbarLayout.setTitle("这是标题");
        //通过CollapsingToolbarLayout修改字体颜色
        mCollapsingToolbarLayout.setExpandedTitleColor(Color.WHITE);//设置还没收缩时状态下字体颜色
        mCollapsingToolbarLayout.setCollapsedTitleTextColor(Color.WHITE);//设置收缩后Toolbar上字体的颜色
        //toolbar navigationicon 改变返回按钮颜色
//        final Drawable upArrow = getResources().getDrawable(R.drawable.vt_arrow);
//        upArrow.setColorFilter(getResources().getColor(R.color.white), PorterDuff.Mode.SRC_ATOP);
//        getSupportActionBar().setHomeAsUpIndicator(upArrow);

//        mCollapsingToolbarLayout.setClipToPadding(false);

//        ViewCompat.setOnApplyWindowInsetsListener(mCollapsingToolbarLayout, new OnApplyWindowInsetsListener() {
//            @Override
//            public WindowInsetsCompat onApplyWindowInsets(View v, WindowInsetsCompat insets) {
//                //insets.replaceSystemWindowInsets(0, 0, 0, 0); 该行代码无效
//                //  return insets.consumeSystemWindowInsets();
//                return insets;
//            }
//        });


        mWebView = (WebView) findViewById(R.id.collapsing_webview);
        //设置支持js
        mWebView.getSettings().setJavaScriptEnabled(true);
        //!!设置跳转的页面始终在当前WebView打开
        mWebView.setWebViewClient(new WebViewClient());
        mWebView.loadUrl("https://www.baidu.com");


        //

        FloatingActionButton fab= ((FloatingActionButton) findViewById(R.id.collapsing_fab));
        fab.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Snackbar.make(v,"floatingActionBtn",Snackbar.LENGTH_SHORT)
                        .setAction("action", new View.OnClickListener() {
                            @Override
                            public void onClick(View v) {
                                ToastUtils.s(mContext,"仙剑奇侠传");
                            }
                        }).show();
            }
        });
    }
}
