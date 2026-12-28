package com.voctex.feature.currency;

import android.app.Application;

import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.MutableLiveData;

import com.voctex.data.currency.CurrencyRepository;
import com.voctex.data.currency.ExchangeRates;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.json.JSONException;

/** 在页面重建时保留后台请求和最近一次有效的汇率。 */
public final class CurrencyViewModel extends AndroidViewModel {
    private final ExecutorService worker = Executors.newSingleThreadExecutor();
    private final CurrencyRepository repository;
    final MutableLiveData<ExchangeRates> rates = new MutableLiveData<>();
    final MutableLiveData<Status> status = new MutableLiveData<>();
    enum Status { LOADING, READY, FAILED }

    /** 优先显示本地缓存，超过一小时或缓存不可用时请求更新。 */
    public CurrencyViewModel(Application app) {
        super(app);
        repository = new CurrencyRepository(app);
        rates.setValue(repository.cached());
        if (rates.getValue() == null || repository.expired()) {
            refresh();
        } else {
            status.setValue(Status.READY);
        }
    }

    /** 合并重复点击，仅在校验成功后替换缓存，失败时保留原有数据供离线换算。 */
    void refresh() {
        if (status.getValue() == Status.LOADING) return;
        status.setValue(Status.LOADING);
        worker.execute(() -> {
            try {
                rates.postValue(repository.refresh());
                status.postValue(Status.READY);
            } catch (IOException | JSONException | NumberFormatException error) {
                status.postValue(Status.FAILED);
            }
        });
    }

    /** 永久离开页面时释放后台线程。 */
    @Override
    protected void onCleared() {
        worker.shutdownNow();
    }
}
