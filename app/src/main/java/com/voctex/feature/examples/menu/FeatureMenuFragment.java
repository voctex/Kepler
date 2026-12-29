package com.voctex.feature.examples.menu;

import android.content.Intent;
import android.view.Gravity;

import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.voctex.R;
import com.voctex.app.KeplerApplication;
import com.voctex.banner.BannerLayout;
import com.voctex.banner.interfac.IBannerEntity;
import com.voctex.core.ui.DemoFragment;
import com.voctex.core.util.ToastUtils;
import com.voctex.feature.examples.animation.LoadingDemoActivity;
import com.voctex.feature.examples.animation.RotationDemoActivity;
import com.voctex.feature.examples.contacts.ContactsDemoActivity;
import com.voctex.feature.examples.gallery.view.CollapsingToolbarActivity;
import com.voctex.feature.examples.gallery.view.LayoutGalleryActivity;
import com.voctex.feature.examples.rx.RxJavaActivity;
import com.voctex.feature.examples.tabs.SlidingTabsActivity;

import java.util.ArrayList;
import java.util.List;

/** 在「更多功能」中展示旧版推荐页的图片轮播和菜单。 */
public class FeatureMenuFragment extends DemoFragment {
    private static final int[] IMAGES = {R.mipmap.pic_one, R.mipmap.pic_two,
            R.mipmap.pic_three, R.mipmap.pic_four, R.mipmap.pic_five};
    private BannerLayout banner;

    /** 返回包含轮播和菜单的可滚动布局。 */
    @Override
    protected int getLayout() {
        return R.layout.fragment_feature_menu;
    }

    /** 绑定 Banner 2.0 本地图片、指示点及菜单点击事件。 */
    @Override
    protected void initView() {
        List<IBannerEntity> images = new ArrayList<>();
        for (int image : IMAGES) {
            images.add(() -> "android.resource://" + mContext.getPackageName() + "/" + image);
        }
        banner = mViewGroup.findViewById(R.id.first_banner);
        banner.setEntities(images, (url, view) -> Glide.with(this).load(url).centerCrop().into(view));
        banner.setPointColor(ContextCompat.getColor(mContext, R.color.white),
                ContextCompat.getColor(mContext, R.color.colorAccent));
        banner.setPointPotision(Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL);
        banner.setOnBannerClickListener((position, item) -> ToastUtils.s(mContext,
                getString(R.string.feature_slide_number, position + 1, IMAGES.length)));

        RecyclerView menu = mViewGroup.findViewById(R.id.first_recyclerview);
        menu.setLayoutManager(new LinearLayoutManager(mContext));
        List<FeatureMenuItem> items = new ArrayList<>();
        for (String title : getResources().getStringArray(R.array.first_recycler_list)) {
            FeatureMenuItem item = new FeatureMenuItem();
            item.setTitle(title);
            items.add(item);
        }
        FeatureMenuAdapter adapter = new FeatureMenuAdapter(menu, items);
        adapter.setOnItemClickListener((view, item, position) -> openFeature(position));
        menu.setAdapter(adapter);
    }

    /** 交由 Banner 处理触摸和窗口可见性，首屏停留 2 秒，后续每页停留 4.5 秒。 */
    @Override
    public void onResume() {
        super.onResume();
        banner.schedule(2000, 4500);
    }

    /** 页面失去交互时撤销轮播计时，返回时重新开始。 */
    @Override
    public void onPause() {
        banner.stop();
        super.onPause();
    }

    /** 页面销毁后不再持有轮播视图。 */
    @Override
    public void onDestroyView() {
        banner = null;
        super.onDestroyView();
    }

    /** 按 first_recycler_list 中的位置切换主题或打开示例页。 */
    private void openFeature(int position) {
        if (position == 0) {
            KeplerApplication.toggleTheme(requireContext());
            return;
        }
        Class<?> destination = switch (position) {
            case 1 -> SlidingTabsActivity.class;
            case 2 -> LoadingDemoActivity.class;
            case 3 -> LayoutGalleryActivity.class;
            case 4 -> CollapsingToolbarActivity.class;
            case 5 -> ContactsDemoActivity.class;
            case 6 -> RotationDemoActivity.class;
            case 7 -> RxJavaActivity.class;
            default -> throw new IndexOutOfBoundsException("Feature " + position);
        };
        startActivity(new Intent(requireContext(), destination));
    }
}
