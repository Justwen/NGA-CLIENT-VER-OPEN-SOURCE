package sp.phone.mvp.contract;

import android.content.Intent;
import android.os.Bundle;

import java.util.Map;

import gov.anzong.androidnga.http.OnHttpCallBack;
import com.client.androidnga.core.data.model.ThreadInfo;
import com.client.androidnga.core.data.model.ThreadPostInfo;

import sp.phone.param.ArticleListParam;

/**
 *
 * @author Justwen
 * @date 2017/11/22
 */

public interface ArticleListContract {

    interface Presenter {

        void loadPage(ArticleListParam param);

        void banThisSB(ThreadPostInfo row);

        void postComment(ArticleListParam param, ThreadPostInfo row);

        void postSupportTask(int tid, int pid);

        void postOpposeTask(int tid, int pid);

        void quote(ArticleListParam param, ThreadPostInfo row);

        void cachePage();

        void loadCachePage();
    }

    interface View {

        void setRefreshing(boolean refreshing);

        boolean isRefreshing();

        void hideLoadingView();

        void setData(ThreadInfo data);

        void startPostActivity(Intent intent);

        void showPostCommentDialog(String prefix, Bundle bundle);

        /** 点赞/踩成功后，用服务端返回的变动值与最终状态更新评分并刷新列表 */
        void updateSupportScore(int pid, int delta, int finalVote);
    }

    interface Model {

        void loadPage(ArticleListParam param, OnHttpCallBack<ThreadInfo> callBack);

        void loadPage(ArticleListParam param, Map<String, String> header, OnHttpCallBack<ThreadInfo> callBack);

        void cachePage(ArticleListParam param, String rawData);

        void loadCachePage(ArticleListParam param, OnHttpCallBack<ThreadInfo> callBack);
    }
}
