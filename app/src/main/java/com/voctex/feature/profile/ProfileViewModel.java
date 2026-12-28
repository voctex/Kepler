package com.voctex.feature.profile;

import android.app.Application;
import android.database.SQLException;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;

import com.voctex.app.KeplerApplication;
import com.voctex.data.notes.NoteTotals;
import com.voctex.data.notes.NotesRepository;

import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 个人页只读取汇总结果，不将整份备忘录列表加载到内存。 */
public final class ProfileViewModel extends AndroidViewModel {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final MutableLiveData<NoteTotals> totals = new MutableLiveData<>();

    /** 绑定当前应用的本地数据库。 */
    public ProfileViewModel(Application app) {
        super(app);
    }

    /** 返回只读的统计数据，查询失败时发布空值。 */
    public LiveData<NoteTotals> totals() {
        return totals;
    }

    /** 在后台按本地自然日统计当前记录，返回个人页时重新计算。 */
    public void refresh() {
        worker.execute(() -> {
            Calendar day = Calendar.getInstance();
            day.setTimeInMillis(System.currentTimeMillis());
            day.set(Calendar.HOUR_OF_DAY, 0);
            day.set(Calendar.MINUTE, 0);
            day.set(Calendar.SECOND, 0);
            day.set(Calendar.MILLISECOND, 0);
            long start = day.getTimeInMillis();
            day.add(Calendar.DAY_OF_MONTH, 1);
            try {
                NotesRepository db = this.<KeplerApplication>getApplication().notes();
                totals.postValue(db.totals(start, day.getTimeInMillis()));
            } catch (SQLException error) {
                totals.postValue(null);
            }
        });
    }

    /** 页面被永久移除后释放后台线程。 */
    @Override
    protected void onCleared() {
        worker.shutdown();
    }
}
