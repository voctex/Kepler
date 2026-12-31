package com.voctex.feature.notes;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModelProvider;
import androidx.lifecycle.ViewModelStoreOwner;

import com.voctex.app.KeplerApplication;
import com.voctex.data.nfc.NfcHistoryDatabase;
import com.voctex.data.notes.Note;
import com.voctex.data.notes.NotesRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** 汇总本机备忘录与 NFC 读写历史，在后台线程刷新供「记录」时间轴页展示。 */
public final class RecordsViewModel extends AndroidViewModel {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final NotesRepository notesRepository;
    private NfcHistoryDatabase nfcDatabase;
    private final MutableLiveData<Snapshot> mutableSnapshot = new MutableLiveData<>();
    final LiveData<Snapshot> snapshot = mutableSnapshot;
    private volatile boolean loading;

    /** 单条统一时间轴记录。 */
    public static final class RecordItem {
        public enum Kind {
            NOTE,
            NFC_READ,
            NFC_WRITE
        }

        public final long id;
        @NonNull public final Kind kind;
        public final long timestamp;
        @NonNull public final String title;
        @NonNull public final String preview;

        public RecordItem(long id, @NonNull Kind kind, long timestamp,
                          @NonNull String title, @NonNull String preview) {
            this.id = id;
            this.kind = kind;
            this.timestamp = timestamp;
            this.title = title;
            this.preview = preview;
        }
    }

    /** 记录快照：包含按时间倒序合并后的全量记录、备忘录总数及是否读取异常。 */
    static final class Snapshot {
        @NonNull final List<RecordItem> items;
        final int totalNotes;
        final boolean error;

        Snapshot(@NonNull List<RecordItem> items, int totalNotes, boolean error) {
            this.items = items;
            this.totalNotes = totalNotes;
            this.error = error;
        }
    }

    static RecordsViewModel forPage(ViewModelStoreOwner owner, Application application) {
        return new ViewModelProvider(owner, new ViewModelProvider.AndroidViewModelFactory(application))
                .get(RecordsViewModel.class);
    }

    public RecordsViewModel(@NonNull Application app) {
        super(app);
        notesRepository = ((KeplerApplication) app).notes();
        refresh();
    }

    /** 在单线程队列中刷新备忘录与 NFC 历史，避免阻塞主线程。 */
    void refresh() {
        if (loading) {
            return;
        }
        loading = true;
        worker.execute(() -> {
            List<RecordItem> merged = new ArrayList<>();
            int noteCount = 0;
            boolean notesFailed = false;
            boolean nfcFailed = false;

            try {
                List<Note> notes = notesRepository.list();
                noteCount = notes.size();
                for (Note note : notes) {
                    merged.add(new RecordItem(
                            note.id == null ? 0L : note.id,
                            RecordItem.Kind.NOTE,
                            note.updated,
                            note.title,
                            note.body
                    ));
                }
            } catch (RuntimeException e) {
                notesFailed = true;
            }

            try {
                if (nfcDatabase == null) {
                    nfcDatabase = NfcHistoryDatabase.open(getApplication());
                }
                List<NfcHistoryDatabase.Summary> summaries = nfcDatabase.history().list();
                for (NfcHistoryDatabase.Summary summary : summaries) {
                    merged.add(new RecordItem(
                            summary.id,
                            summary.written ? RecordItem.Kind.NFC_WRITE : RecordItem.Kind.NFC_READ,
                            summary.created,
                            "",
                            summary.preview == null ? "" : summary.preview
                    ));
                }
            } catch (RuntimeException e) {
                nfcFailed = true;
            }

            merged.sort((a, b) -> Long.compare(b.timestamp, a.timestamp));
            boolean allFailed = notesFailed && nfcFailed;
            mutableSnapshot.postValue(new Snapshot(Collections.unmodifiableList(merged), noteCount, allFailed));
            loading = false;
        });
    }

    @Override
    protected void onCleared() {
        worker.execute(() -> {
            if (nfcDatabase != null) {
                nfcDatabase.close();
                nfcDatabase = null;
            }
        });
        worker.shutdown();
    }
}
