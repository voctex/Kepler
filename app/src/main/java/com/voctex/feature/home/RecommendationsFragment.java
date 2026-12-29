package com.voctex.feature.home;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;

import com.voctex.R;
import com.voctex.codetools.CodeToolsActivity;
import com.voctex.databinding.FragmentRecommendationsBinding;
import com.voctex.databinding.ItemRecommendationBinding;
import com.voctex.feature.currency.CurrencyActivity;
import com.voctex.feature.examples.menu.MoreFeaturesActivity;
import com.voctex.feature.notes.NotesActivity;

public final class RecommendationsFragment extends Fragment {
    /** 指定可滚动的推荐页布局。 */
    public RecommendationsFragment() {
        super(R.layout.fragment_recommendations);
    }

    /** 为当前推荐页绑定本地功能和独立扫码模块的入口。 */
    @Override
    public void onViewCreated(@NonNull View view, Bundle state) {
        var binding = FragmentRecommendationsBinding.bind(view);
        bindEntry(binding.notesEntry, R.drawable.notes_book,
                R.string.notes, R.string.notes_hint, NotesActivity.class);
        bindEntry(binding.currencyEntry, R.drawable.currency_exchange,
                R.string.currency_title, R.string.currency_hint, CurrencyActivity.class);
        bindEntry(binding.codesEntry, com.voctex.codetools.R.drawable.codes_entry_icon,
                com.voctex.codetools.R.string.codes_title, com.voctex.codetools.R.string.codes_hint,
                CodeToolsActivity.class);
        bindEntry(binding.moreFeaturesEntry, R.drawable.more_features,
                R.string.more_features, R.string.more_features_hint, MoreFeaturesActivity.class);
    }

    /** 用图标和文案配置卡片，点击后打开指定 Activity。 */
    private void bindEntry(ItemRecommendationBinding card, int icon, int title, int hint,
                           Class<? extends Activity> destination) {
        card.entryIcon.setImageResource(icon);
        card.entryTitle.setText(title);
        card.entryHint.setText(hint);
        card.getRoot().setOnClickListener(v -> startActivity(new Intent(requireContext(), destination)));
    }
}
