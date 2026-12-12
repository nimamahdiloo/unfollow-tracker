package com.nima.unfollowtracker;
import android.app.Dialog;
import android.os.Handler;
import android.os.Looper;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.JavascriptInterface;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import org.json.JSONArray;
import org.json.JSONObject;

@CapacitorPlugin(name = "InstagramLogin")
public class InstagramLoginPlugin extends Plugin {

    private boolean isFetching = false;
    private boolean isResolved = false;

    @PluginMethod
    public void openLogin(PluginCall call) {
        isFetching = false;
        isResolved = false;

        getActivity().runOnUiThread(() -> {
            Dialog dialog = new Dialog(getActivity(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);
            WebView webView = new WebView(getActivity());
            webView.setLayoutParams(new ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.MATCH_PARENT
            ));

            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setDatabaseEnabled(true);

            CookieManager cookieManager = CookieManager.getInstance();
            cookieManager.setAcceptCookie(true);
            cookieManager.setAcceptThirdPartyCookies(webView, true);

            webView.addJavascriptInterface(new Object() {
                @JavascriptInterface
                public void onSuccess(String jsonStr) {
                    if (isResolved) return;
                    isResolved = true;
                    getActivity().runOnUiThread(() -> {
                        try {
                            dialog.dismiss();
                            JSONObject obj = new JSONObject(jsonStr);
                            JSONArray f1 = obj.optJSONArray("followers");
                            JSONArray f2 = obj.optJSONArray("following");

                            JSArray jsF1 = new JSArray();
                            if (f1 != null) {
                                for (int i = 0; i < f1.length(); i++) jsF1.put(f1.getString(i));
                            }
                            JSArray jsF2 = new JSArray();
                            if (f2 != null) {
                                for (int i = 0; i < f2.length(); i++) jsF2.put(f2.getString(i));
                            }

                            JSObject ret = new JSObject();
                            ret.put("followers", jsF1);
                            ret.put("following", jsF2);
                            call.resolve(ret);
                        } catch (Exception e) {
                            call.reject("Parse error: " + e.getMessage());
                        }
                    });
                }

                @JavascriptInterface
                public void onError(String errMsg) {
                    if (isResolved) return;
                    isResolved = true;
                    getActivity().runOnUiThread(() -> {
                        dialog.dismiss();
                        call.reject(errMsg);
                    });
                }
            }, "IgBridge");

            webView.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    super.onPageFinished(view, url);
                    if (isFetching || isResolved) return;

                    String cookies = cookieManager.getCookie("https://www.instagram.com");
                    if (cookies != null && cookies.contains("sessionid=") && cookies.contains("ds_user_id=")) {
                        String dsUserId = extractCookie(cookies, "ds_user_id");
                        String csrfToken = extractCookie(cookies, "csrftoken");
                        if (!dsUserId.isEmpty() && !csrfToken.isEmpty()) {
                            isFetching = true;
                            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                                injectFetchScript(view, dsUserId, csrfToken);
                            }, 2000);
                        }
                    }
                }
            });

            dialog.setOnCancelListener(d -> {
                if (!isResolved) {
                    isResolved = true;
                    call.reject("ورود لغو شد.");
                }
            });

            dialog.setContentView(webView);
            dialog.show();
            webView.loadUrl("https://www.instagram.com/accounts/login/");
        });
    }

    private void injectFetchScript(WebView view, String userId, String csrfToken) {
        String js = "(async function() {" +
                "try {" +
                "  var ov = document.createElement('div');" +
                "  ov.id = 'ut-overlay';" +
                "  ov.style.cssText = 'position:fixed;inset:0;z-index:999999;background:rgba(9,13,22,0.96);color:#f8fafc;display:flex;flex-direction:column;align-items:center;justify-content:center;font-family:sans-serif;text-align:center;padding:24px;direction:rtl;';" +
                "  ov.innerHTML = '<div style=\"font-size:2.2rem;margin-bottom:12px;\">⏳</div><h3 style=\"margin:0 0 8px;color:#38bdf8;\">در حال همگام‌سازی...</h3><p id=\"ut-msg\" style=\"margin:0;color:#cbd5e1;font-size:14px;line-height:1.7;\">در حال دریافت لیست فالوورها و فالوینگ‌ها... لطفاً صفحه را نبندید.</p>';" +
                "  document.body.appendChild(ov);" +
                "  var msgEl = document.getElementById('ut-msg');" +
                "  function sleep(ms){ return new Promise(function(r){ setTimeout(r, ms); }); }" +
                "  function randDelay(min, max){ return Math.floor(Math.random() * (max - min + 1)) + min; }" +
                "  async function fetchList(type) {" +
                "    var users = [];" +
                "    var maxId = '';" +
                "    var page = 0;" +
                "    var retries = 0;" +
                "    while (page < 100) {" +
                "      var url = '/api/v1/friendships/' + '" + userId + "' + '/' + type + '/?count=50' + (maxId ? '&max_id=' + encodeURIComponent(maxId) : '');" +
                "      var res = await fetch(url, {" +
                "        method: 'GET'," +
                "        credentials: 'include'," +
                "        headers: {" +
                "          'X-IG-App-ID': '936619743392459'," +
                "          'X-CSRFToken': '" + csrfToken + "'," +
                "          'X-Requested-With': 'XMLHttpRequest'" +
                "        }" +
                "      });" +
                "      if (res.status === 429) {" +
                "        if (retries < 2) {" +
                "          retries++;" +
                "          msgEl.innerText = 'محدودیت موقت اینستاگرام؛ صبر هوشمند ۱۰ ثانیه‌ای (تلاش ' + retries + ' از ۲)...';" +
                "          await sleep(10000);" +
                "          continue;" +
                "        }" +
                "        if (users.length > 0) break;" +
                "        throw new Error('HTTP 429: اینستاگرام موقتاً درخواست را محدود کرد.');" +
                "      }" +
                "      if (!res.ok) throw new Error('HTTP ' + res.status);" +
                "      retries = 0;" +
                "      var data = await res.json();" +
                "      if (data && data.users) {" +
                "        data.users.forEach(function(u){ if (u.username) users.push(u.username.trim().toLowerCase()); });" +
                "      }" +
                "      msgEl.innerText = 'در حال دریافت ' + (type === 'followers' ? 'فالوورها' : 'فالوینگ‌ها') + ': ' + users.length + ' نفر...';" +
                "      maxId = data.next_max_id;" +
                "      page++;" +
                "      if (!maxId) break;" +
                "      await sleep(randDelay(1800, 3500));" +
                "    }" +
                "    return Array.from(new Set(users));" +
                "  }" +
                "  var f1 = await fetchList('followers');" +
                "  await sleep(randDelay(2200, 3800));" +
                "  var f2 = await fetchList('following');" +
                "  IgBridge.onSuccess(JSON.stringify({ followers: f1, following: f2 }));" +
                "} catch (e) {" +
                "  IgBridge.onError(e && e.message ? e.message : String(e));" +
                "}" +
                "})();";
        view.evaluateJavascript(js, null);
    }

    private String extractCookie(String cookies, String key) {
        String[] parts = cookies.split(";");
        for (String part : parts) {
            String trimmed = part.trim();
            if (trimmed.startsWith(key + "=")) {
                return trimmed.substring((key + "=").length());
            }
        }
        return "";
    }
}
