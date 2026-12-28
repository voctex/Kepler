package com.voctex.feature.examples.contacts;

import android.Manifest;
import android.os.Bundle;
import android.view.View;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.recyclerview.widget.DefaultItemAnimator;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;
import com.voctex.R;
import com.voctex.core.ui.DemoActivity;
import com.voctex.core.util.ToastUtils;
import com.voctex.feature.examples.gallery.adapter.DemoListAdapter;

import java.util.ArrayList;
import java.util.List;

/** 联系人示例仅显示模拟数据，拒绝权限时仍可浏览。 */
public class ContactsDemoActivity extends DemoActivity {
    private final ActivityResultLauncher<String> permission =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(),
                    granted -> {
                        if (granted) ToastUtils.s(this, getString(R.string.permission_granted_contacts));
                    });

    /** 首次打开时演示系统授权流程，重建时不重复请求。 */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_contacts_demo);
        initView();
        if (savedInstanceState == null) permission.launch(Manifest.permission.READ_CONTACTS);
    }

    private void initView() {

        RecyclerView recyclerView= ((RecyclerView) findViewById(R.id.contact_recyclerview));

        recyclerView.setHasFixedSize(true);
        recyclerView.setItemAnimator(new DefaultItemAnimator());

        //设置一个垂直方向的layout manager
        int orientation = LinearLayoutManager.VERTICAL;
        recyclerView.setLayoutManager(new LinearLayoutManager(mContext, orientation, false));

        List<String> mList=new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            mList.add("位置为："+i);
        }

        DemoListAdapter tabLayoutAdapter=new DemoListAdapter(recyclerView,mList);

        recyclerView.setAdapter(tabLayoutAdapter);


        FloatingActionButton fab= ((FloatingActionButton) findViewById(R.id.contact_fab));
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
