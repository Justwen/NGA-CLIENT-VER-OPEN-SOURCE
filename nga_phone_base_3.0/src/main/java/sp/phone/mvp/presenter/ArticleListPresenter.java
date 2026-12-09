package sp.phone.mvp.presenter;

import android.content.Intent;
import android.os.Bundle;
import android.util.ArrayMap;

import com.client.androidnga.core.data.model.ThreadInfo;
import com.client.androidnga.core.data.model.ThreadPostInfo;
import com.justwen.androidnga.base.activity.ARouterConstants;

import java.util.Map;

import gov.anzong.androidnga.R;
import gov.anzong.androidnga.Utils;
import gov.anzong.androidnga.activity.fragment.ForumWebFragment;
import gov.anzong.androidnga.base.util.ContextUtils;
import gov.anzong.androidnga.base.util.PreferenceUtils;
import gov.anzong.androidnga.base.util.ToastUtils;
import gov.anzong.androidnga.http.OnHttpCallBack;
import sp.phone.common.UserManager;
import sp.phone.common.UserManagerImpl;
import sp.phone.mvp.contract.ArticleListContract;
import sp.phone.mvp.model.ArticleListModel;
import sp.phone.param.ArticleListParam;
import sp.phone.rxjava.BaseSubscriber;
import sp.phone.rxjava.RxUtils;
import sp.phone.task.LikeTask;
import sp.phone.ui.fragment.ArticleListFragment;
import sp.phone.util.ARouterUtils;
import sp.phone.util.FunctionUtils;
import sp.phone.util.StringUtils;

/**
 * Created by Justwen on 2017/11/22.
 */

public class ArticleListPresenter extends BasePresenter<ArticleListFragment, ArticleListModel> implements ArticleListContract.Presenter {

    private LikeTask mLikeTask;

    private ThreadInfo mThreadData;

    private ArticleListParam mRequestParam;

    private final Map<String, String> mHeaderMap = new ArrayMap<>();

    private boolean mUserCompatMode = false;

    private class ArticleCallback implements OnHttpCallBack<ThreadInfo> {
        @Override
        public void onError(String text) {
            if (mBaseView != null) {
                mBaseView.hideLoadingView();
                mBaseView.setRefreshing(false);
                mBaseView.showToast(text);
            }
        }

        @Override
        public void onError(String msg, Throwable t) {
            if (mBaseView != null && t instanceof ArticleListModel.ServerException) {
                if (PreferenceUtils.getData(ContextUtils.getString(gov.anzong.androidnga.common.R.string.pref_show_with_app_api), false)) {
                    mBaseModel.loadPageWithAppApi(mRequestParam, mHeaderMap,  mAppApiCallback);
                } else if (PreferenceUtils.getData(ContextUtils.getString(gov.anzong.androidnga.common.R.string.pref_show_with_webview), true)) {
                    onError(msg);
                    showWithWebView();
                }
            } else {
                onError(msg);
            }
        }

        @Override
        public void onSuccess(ThreadInfo data) {
            if (mBaseView != null) {
                mThreadData = data;
                mBaseView.setRefreshing(false);
                mBaseView.setData(data);
                RxUtils.postDelay(300, new BaseSubscriber<Long>() {
                    @Override
                    public void onNext(Long aLong) {
                        if (mBaseView != null) {
                            mBaseView.hideLoadingView();
                        }
                    }
                });
            }
        }
    };

    private class RetryCallback extends ArticleCallback {

        @Override
        public void onError(String msg, Throwable t) {
            if (!(t instanceof ArticleListModel.ServerException) || !retryWithNewAccount()) {
                super.onError(msg, t);
            }
        }
    }

    private final OnHttpCallBack<ThreadInfo> mAppApiCallback = new ArticleCallback() {
        @Override
        public void onError(String msg, Throwable t) {
            if (mBaseView == null) {
                return;
            }
            onError(msg);
            if (PreferenceUtils.getData(ContextUtils.getString(gov.anzong.androidnga.common.R.string.pref_show_with_webview), true)) {
                showWithWebView();
            }
        }

        @Override
        public void onSuccess(ThreadInfo data) {
            mUserCompatMode = true;
            ToastUtils.success("使用兼容模式打开");
            super.onSuccess(data);
        }
    };

    private final OnHttpCallBack<ThreadInfo> mRetryCallback = new RetryCallback();

    private final OnHttpCallBack<ThreadInfo> mDataCallBack = new ArticleCallback();

    @Override
    protected ArticleListModel onCreateModel() {
        return new ArticleListModel();
    }

    private boolean retryWithNewAccount() {
        if (mBaseView == null) {
            return false;
        }
        int userCount = UserManagerImpl.getInstance().getUserSize();
        String cookie = UserManagerImpl.getInstance().getNextCookie();
        if (userCount < 2 || cookie == null) {
            return false;
        }
        Map<String, String> header = new ArrayMap<>();
        header.put("Cookie", cookie);
        mBaseModel.loadPage(mRequestParam, header, mDataCallBack);
        return true;
    }

    @Override
    public void loadPage(ArticleListParam param) {
        mBaseView.setRefreshing(true);
        if (mUserCompatMode) {
            mBaseModel.loadPageWithAppApi(param, mHeaderMap, mAppApiCallback);
        } else {
            mBaseModel.loadPage(param, mHeaderMap, mRetryCallback);
        }
    }

    private void showWithWebView() {
        ARouterUtils.build(ARouterConstants.ACTIVITY_FRAGMENT_TEMPLATE)
                .withString("url", getCurrentUrl())
                .withString("title", mRequestParam.title)
                .withString("fragment", ForumWebFragment.class.getName())
                .navigation(mBaseView.getContext());
        mBaseView.finish();
    }

    private String getCurrentUrl() {
        StringBuilder builder = new StringBuilder();
        builder.append(Utils.getNGAHost()).append("read.php?");
        if (mRequestParam.pid != 0) {
            builder.append("pid=").append(mRequestParam.pid);
        } else {
            builder.append("tid=").append(mRequestParam.tid);
        }
        return builder.toString();
    }

    public ArticleListPresenter(ArticleListParam articleListParam) {
        mRequestParam = articleListParam;
    }

    public ArticleListPresenter() {
    }

    @Override
    public void banThisSB(ThreadPostInfo row) {
        if (row.isAnonymous) {
            mBaseView.showToast(R.string.cannot_add_to_blacklist_cause_anony);
        } else {
            UserManager um = UserManagerImpl.getInstance();
            if (row.isBlocked) {
                row.isBlocked = false;
                um.removeFromBlackList(String.valueOf(row.authorId));
                mBaseView.showToast(R.string.remove_from_blacklist_success);
            } else {
                row.isBlocked = true;
                um.addToBlackList(row.author, String.valueOf(row.authorId));
                mBaseView.showToast(R.string.add_to_blacklist_success);
            }
        }
    }

    @Override
    public void postComment(ArticleListParam param, ThreadPostInfo row) {
        final String quoteRegex = "\\[quote\\]([\\s\\S])*\\[/quote\\]";
        final String replayRegex = "\\[b\\]Reply to \\[pid=\\d+,\\d+,\\d+\\]Reply\\[/pid\\] Post by .+?\\[/b\\]";
        StringBuilder postPrefix = new StringBuilder();
        String content = row.rawContent
                .replaceAll(quoteRegex, "")
                .replaceAll(replayRegex, "");
        final String postTime = row.postDate;
        content = FunctionUtils.checkContent(content);
        content = StringUtils.unEscapeHtml(content);
        final String name = row.author;
        final String uid = String.valueOf(row.authorId);
        String tidStr = String.valueOf(param.tid);
        if (row.pid != 0) {
            postPrefix.append("[quote][pid=")
                    .append(row.pid)
                    .append(',').append(tidStr).append(",").append(param.page)
                    .append("]")// Topic
                    .append("Reply");
            if (row.isAnonymous) {// 是匿名的人
                postPrefix.append("[/pid] [b]Post by [uid=")
                        .append("-1")
                        .append("]")
                        .append(name)
                        .append("[/uid][color=gray](")
                        .append(row.lou)
                        .append("楼)[/color] (");
            } else {
                postPrefix.append("[/pid] [b]Post by [uid=")
                        .append(uid)
                        .append("]")
                        .append(name)
                        .append("[/uid] (");
            }
            postPrefix.append(postTime)
                    .append("):[/b]\n")
                    .append(content)
                    .append("[/quote]\n");
        }

        Bundle bundle = new Bundle();
        bundle.putInt("pid", row.pid);
        bundle.putInt("fid", row.fid);
        bundle.putInt("tid", param.tid);

        String prefix = StringUtils.removeBrTag(postPrefix.toString());
        if (!StringUtils.isEmpty(prefix)) {
            prefix = prefix + "\n";
        }
        mBaseView.showPostCommentDialog(prefix, bundle);
    }

    @Override
    public void postSupportTask(int tid, int pid) {
        if (mLikeTask == null) {
            mLikeTask = new LikeTask();
        }
        mLikeTask.execute(tid, pid, LikeTask.SUPPORT, (message, success, delta, finalVote) -> {
            ToastUtils.success(message);
            if (success && mBaseView != null) {
                mBaseView.updateSupportScore(pid, delta, finalVote);
            }
        });
    }

    @Override
    public void postOpposeTask(int tid, int pid) {
        if (mLikeTask == null) {
            mLikeTask = new LikeTask();
        }
        mLikeTask.execute(tid, pid, LikeTask.OPPOSE, (message, success, delta, finalVote) -> {
            ToastUtils.success(message);
            if (success && mBaseView != null) {
                mBaseView.updateSupportScore(pid, delta, finalVote);
            }
        });
    }

    @Override
    public void quote(ArticleListParam param, ThreadPostInfo row) {
        ThreadPostInfo postInfo = row;
        final String quoteRegex = "\\[quote\\]([\\s\\S])*\\[/quote\\]";
        final String replayRegex = "\\[b\\]Reply to \\[pid=\\d+,\\d+,\\d+\\]Reply\\[/pid\\] Post by .+?\\[/b\\]";
        StringBuilder postPrefix = new StringBuilder();
        String content = row.rawContent
                .replaceAll(quoteRegex, "")
                .replaceAll(replayRegex, "");
        final String postTime = row.postDate;
        String mention = null;
        final String name = postInfo.author;
        final String uid = String.valueOf(postInfo.authorId);
        content = FunctionUtils.checkContent(content);
        content = StringUtils.unEscapeHtml(content);
        String tidStr = String.valueOf(param.tid);
        if (postInfo.pid != 0) {
            mention = name;
            postPrefix.append("[quote][pid=")
                    .append(postInfo.pid)
                    .append(',').append(tidStr).append(",").append(param.page)
                    .append("]")// Topic
                    .append("Reply");
            if (postInfo.isAnonymous) {// 是匿名的人
                postPrefix.append("[/pid] [b]Post by [uid=")
                        .append("-1")
                        .append("]")
                        .append(name)
                        .append("[/uid][color=gray](")
                        .append(row.lou)
                        .append("楼)[/color] (");
            } else {
                postPrefix.append("[/pid] [b]Post by [uid=")
                        .append(uid)
                        .append("]")
                        .append(name)
                        .append("[/uid] (");
            }
            postPrefix.append(postTime)
                    .append("):[/b]\n")
                    .append(content)
                    .append("[/quote]\n");
        }

        Intent intent = new Intent();
        if (!StringUtils.isEmpty(mention)) {
            intent.putExtra("mention", mention);
        }
        intent.putExtra("prefix", StringUtils.removeBrTag(postPrefix.toString()));
        intent.putExtra("tid", tidStr);
        intent.putExtra("action", "reply");
        mBaseView.startPostActivity(intent);
    }

    @Override
    public void cachePage() {
        if (mThreadData != null) {
            mBaseModel.cachePage(mRequestParam, mThreadData.getRawData());
        }
    }

    @Override
    public void loadCachePage() {

    }

    @Override
    public void onViewCreated() {
        if (mRequestParam != null && mRequestParam.loadCache) {
            mBaseModel.loadCachePage(mRequestParam, mDataCallBack);
        }
    }

    @Override
    protected void onResume() {
        if (mRequestParam != null && !mRequestParam.loadCache && mThreadData == null) {
            loadPage(mRequestParam);
        }
        super.onResume();
    }
}
