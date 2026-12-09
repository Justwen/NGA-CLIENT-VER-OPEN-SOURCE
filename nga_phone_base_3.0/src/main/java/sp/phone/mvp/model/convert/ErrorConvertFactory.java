package sp.phone.mvp.model.convert;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;

import java.io.IOException;

import gov.anzong.androidnga.R;
import gov.anzong.androidnga.base.util.ContextUtils;

/**
 * Created by Justwen on 2017/11/23.
 */
public class ErrorConvertFactory {

    public static String getErrorMessage(String js) {
        if (js == null || js.isEmpty()) {
            return ContextUtils.getString(R.string.network_error);
        }
        if (js.contains("未登录")) {
            return "请重新登录";
        }
        if (js.contains("无此页")) {
            return ContextUtils.getString(R.string.last_page_prompt);
        }
        try {
            JSONObject root = JSON.parseObject(js);
            JSONObject error = root.getJSONObject("error");
            if (error != null) {
                String message = error.getString("0");
                if (message != null && !message.trim().isEmpty()) {
                    return message;
                }
            }
            JSONObject data = root.getJSONObject("data");
            if (data != null) {
                JSONObject message = data.getJSONObject("__MESSAGE");
                if (message != null) {
                    String text = message.getString("1");
                    if (text != null && !text.trim().isEmpty()) {
                        return text;
                    }
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static String getErrorMessage(Throwable throwable) {
        if (throwable instanceof IOException) {
            return ContextUtils.getString(R.string.network_error);
        }
        return throwable.getMessage() == null
                ? ContextUtils.getString(R.string.network_error)
                : throwable.getMessage();
    }

}
