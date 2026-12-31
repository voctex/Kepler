package com.voctex.feature.notes;

import android.app.Application;
import android.database.SQLException;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import com.voctex.app.KeplerApplication;
import com.voctex.data.notes.Note;
import com.voctex.data.notes.NotesRepository;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 串行执行读写，页面旋转时保留未完成的操作。 */
public final class NotesViewModel extends AndroidViewModel {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final NotesRepository db;
    private final MutableLiveData<List<Note>> mutableRows = new MutableLiveData<>();
    final LiveData<List<Note>> rows = mutableRows;
    private final MutableLiveData<Note> mutableOpened = new MutableLiveData<>();
    final LiveData<Note> opened = mutableOpened;
    private final MutableLiveData<Result> mutableResult = new MutableLiveData<>();
    final LiveData<Result> result = mutableResult;
    enum Result { BUSY, READY, SAVED, ERROR }

    /** 为当前页面取得模型，确保数据库绑定到本次运行的应用实例。 */
    static NotesViewModel forPage(ViewModelStoreOwner owner, Application application) {
        return new ViewModelProvider(owner, new ViewModelProvider.AndroidViewModelFactory(application))
                .get(NotesViewModel.class);
    }

    /** 取得应用级仓库并加载列表。 */
    public NotesViewModel(Application app) {
        super(app);
        db = ((KeplerApplication) app).notes();
        refresh();
    }

    /** 重新读取列表，失败时允许用户重试。 */
    void refresh() {
        execute(() -> {
            mutableRows.postValue(db.list());
            mutableResult.postValue(Result.READY);
        });
    }

    /** 只在打开指定备忘录后加载其完整内容。 */
    void open(long id) {
        execute(() -> {
            Note note = db.find(id);
            if (note != null) mutableOpened.postValue(note);
            mutableResult.postValue(note == null ? Result.ERROR : Result.READY);
        });
    }

    /** 编辑器接收全文后清除一次性事件，避免重建时覆盖草稿。 */
    void consumeOpenedNote() {
        mutableOpened.setValue(null);
    }

    /** 写入指定记录，删除操作仅使用主键；成功后由界面刷新列表。 */
    void write(long id, String title, String body, boolean delete) {
        write(id, title, body, System.currentTimeMillis(), delete);
    }

    /** 按指定记录时间戳写入或删除备忘录；成功后由界面刷新列表。 */
    void write(long id, String title, String body, long updated, boolean delete) {
        execute(() -> {
            boolean ok = delete ? db.delete(id) : db.save(id, title, body, updated);
            mutableResult.postValue(ok ? Result.SAVED : Result.ERROR);
        });
    }

    /** 防止重复提交，并将后台数据库异常转为可恢复的页面状态。 */
    private void execute(Runnable action) {
        if (result.getValue() == Result.BUSY) return;
        mutableResult.setValue(Result.BUSY);
        worker.execute(() -> {
            try {
                action.run();
            } catch (SQLException error) {
                mutableResult.postValue(Result.ERROR);
            }
        });
    }

    /** 关闭页面任务队列，允许已提交的写入完成。 */
    @Override
    protected void onCleared() {
        worker.shutdown();
    }
}
