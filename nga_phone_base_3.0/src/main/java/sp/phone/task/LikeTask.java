package sp.phone.task;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import java.util.HashMap;
import java.util.Map;

import gov.anzong.androidnga.R;
import gov.anzong.androidnga.base.util.ContextUtils;
import io.reactivex.android.schedulers.AndroidSchedulers;
import io.reactivex.schedulers.Schedulers;
import sp.phone.http.OnSimpleHttpCallBack;
import sp.phone.mvp.model.convert.ErrorConvertFactory;
import com.justwen.androidnga.base.network.retrofit.RetrofitHelper;
import com.justwen.androidnga.base.network.retrofit.RetrofitService;
import sp.phone.rxjava.BaseSubscriber;

/**
 * 赞或者踩
 * Created by elrond on 2017/9/1.
 */

public class LikeTask {

    public static final int SUPPORT = 1;

    public static final int OPPOSE = -1;

    /**
     * 带结果与服务端权威数据的回调。
     * @param delta 本次赞数变动值（score 增量）
     * @param finalVote 操作后的最终状态：1=赞、-1=踩、0=取消（未操作）
     */
    public interface OnLikeCallback {
        void onResult(String message, boolean success, int delta, int finalVote);
    }

    private RetrofitService mService;

    private Map<String, String> mParamMap;

    public LikeTask() {
        mService = RetrofitHelper.getInstance().getService();
        mParamMap = new HashMap<>();
        mParamMap.put("__lib", "topic_recommend");
        mParamMap.put("__act", "add");
        mParamMap.put("raw", "3");
        mParamMap.put("pid", "0");
        mParamMap.put("__output", "8");
    }

    /** 保留旧接口，兼容其他调用方 */
    public void execute(int tid, int pid, int like, OnSimpleHttpCallBack<String> callBack) {
        execute(tid, pid, like, (message, success, delta, finalVote) -> callBack.onResult(message));
    }

    public void execute(int tid, int pid, int like, OnLikeCallback callBack) {
        Map<String, String> map = new HashMap<>(mParamMap);
        map.put("value", String.valueOf(like));
        map.put("tid", String.valueOf(tid));
        map.put("pid", String.valueOf(pid));
        mService.post(map)
                .subscribeOn(Schedulers.io())
                .observeOn(AndroidSchedulers.mainThread())
                .subscribe(new BaseSubscriber<String>() {
                    @Override
                    public void onNext(String s) {
                        // 赞/踩是 toggle 语义，服务端自己维护用户的赞踩状态，
                        // 返回的 data.1 是本次赞数变动值（权威数据），data.0 是提示文案：
                        //   data.0="你对这个帖子表示支持"  data.1=+1  已赞
                        //   data.0="你取消了对这个帖子的支持" data.1=-1  取消赞
                        //   data.0="你对这个帖子表示反对"  data.1=-2  赞改踩（或踩）
                        // 客户端应直接用 data.1 更新分数与状态，不能本地写死 +1/-1。
                        try {
                            JSONObject root = JSON.parseObject(s);
                            JSONObject error = root.getJSONObject("error");
                            if (error != null) {
                                String errorMsg = error.getString("0");
                                if (errorMsg != null && !errorMsg.trim().isEmpty()) {
                                    callBack.onResult(errorMsg, false, 0, 0);
                                    return;
                                }
                            }
                            JSONObject data = root.getJSONObject("data");
                            if (data == null) {
                                callBack.onResult(ContextUtils.getString(R.string.network_error), false, 0, 0);
                                return;
                            }
                            String message = data.getString("0");
                            if (message == null || message.trim().isEmpty()) {
                                callBack.onResult(ContextUtils.getString(R.string.network_error), false, 0, 0);
                                return;
                            }
                            // data.1 为本次赞数变动值（可正可负）
                            int delta = data.getIntValue("1");
                            // 推断最终状态：提交方向与 delta 同号 → 处于该状态；异号 → 取消。
                            // 赞(delta=+1/+2)→赞、赞(delta=-1)→取消；踩(delta=-1/-2)→踩、踩(delta=+1)→取消。
                            int finalVote = (like > 0 && delta > 0) || (like < 0 && delta < 0) ? like : 0;
                            callBack.onResult(message, true, delta, finalVote);
                        } catch (Exception e) {
                            callBack.onResult(ContextUtils.getString(R.string.network_error), false, 0, 0);
                        }
                    }

                    @Override
                    public void onError(Throwable throwable) {
                        callBack.onResult(ErrorConvertFactory.getErrorMessage(throwable), false, 0, 0);
                    }
                });

    }
}
