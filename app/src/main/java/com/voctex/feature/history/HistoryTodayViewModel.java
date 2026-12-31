package com.voctex.feature.history;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.voctex.app.KeplerApplication;
import com.voctex.data.history.HistoryBuiltInData;
import com.voctex.data.history.HistoryEvent;
import com.voctex.data.history.HistoryRepository;

import org.json.JSONException;

import java.io.IOException;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;

/** 管理「历史上的今天」数据加载、缓存命中、在线刷新与一键收藏至备忘录。 */
public final class HistoryTodayViewModel extends AndroidViewModel {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final HistoryRepository repository;
    private final AtomicInteger requestSeq = new AtomicInteger();

    private final MutableLiveData<UiState> mutableState = new MutableLiveData<>();
    final LiveData<UiState> state = mutableState;
    private final MutableLiveData<Boolean> mutableNoteSaved = new MutableLiveData<>();
    final LiveData<Boolean> noteSaved = mutableNoteSaved;

    enum Source {
        ONLINE,
        CACHED,
        BUILTIN_EXACT,
        BUILTIN_MONTH
    }

    static final class UiState {
        final int month;
        final int day;
        final boolean loading;
        @NonNull final Source source;
        @NonNull final List<HistoryEvent> events;

        UiState(int month, int day, boolean loading, @NonNull Source source,
                @NonNull List<HistoryEvent> events) {
            this.month = month;
            this.day = day;
            this.loading = loading;
            this.source = source;
            this.events = events;
        }
    }

    public HistoryTodayViewModel(@NonNull Application app) {
        super(app);
        this.repository = new HistoryRepository(app);
    }

    /** 加载指定月/日的历史事迹：先立即展示本地缓存或内置精选，必要时在后台拉取在线数据。 */
    void load(int month, int day, boolean forceRefresh) {
        boolean chinese = isChineseLocale();
        List<HistoryEvent> cached = repository.cached(month, day, chinese);
        boolean hasCache = cached != null && !cached.isEmpty();
        boolean needFetch = forceRefresh || !hasCache || repository.expired(month, day, chinese);

        List<HistoryEvent> initialEvents;
        Source initialSource;
        if (hasCache) {
            initialEvents = cached;
            initialSource = Source.CACHED;
        } else {
            initialEvents = repository.builtIn(month, day, chinese);
            initialSource = HistoryBuiltInData.hasExactDate(month, day, chinese)
                    ? Source.BUILTIN_EXACT : Source.BUILTIN_MONTH;
        }

        int token = requestSeq.incrementAndGet();
        mutableState.setValue(new UiState(month, day, needFetch, initialSource,
                Collections.unmodifiableList(initialEvents)));

        if (!needFetch) {
            return;
        }

        final List<HistoryEvent> fallbackEvents = initialEvents;
        final Source fallbackSource = initialSource;
        worker.execute(() -> {
            try {
                List<HistoryEvent> online = repository.fetchOnline(month, day, chinese);
                if (requestSeq.get() == token) {
                    mutableState.postValue(new UiState(month, day, false, Source.ONLINE,
                            Collections.unmodifiableList(online)));
                }
            } catch (IOException | JSONException error) {
                if (requestSeq.get() == token) {
                    mutableState.postValue(new UiState(month, day, false, fallbackSource,
                            Collections.unmodifiableList(fallbackEvents)));
                }
            }
        });
    }

    /** 在后台线程将一条历史事迹保存到本机备忘录。 */
    void saveAsNote(@NonNull String title, @NonNull String body) {
        worker.execute(() -> {
            try {
                boolean ok = ((KeplerApplication) getApplication()).notes().save(0, title, body);
                mutableNoteSaved.postValue(ok);
            } catch (RuntimeException error) {
                mutableNoteSaved.postValue(false);
            }
        });
    }

    void consumeNoteSaved() {
        mutableNoteSaved.setValue(null);
    }

    private static boolean isChineseLocale() {
        return Locale.CHINA.getLanguage().equalsIgnoreCase(Locale.getDefault().getLanguage());
    }

    @Override
    protected void onCleared() {
        worker.shutdownNow();
    }
}
