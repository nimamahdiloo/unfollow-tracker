package com.nima.unfollowtracker;
import android.app.Dialog;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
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

            setupWebView(webView);
            CookieManager cookieManager = CookieManager.getInstance();
            cookieManager.setAcceptCookie(true);
            cookieManager.setAcceptThirdPartyCookies(webView, true);

            webView.addJavascriptInterface(new Object() {
                @JavascriptInterface
                public void onProgress(String msg) {
                    JSObject p = new JSObject();
                    p.put("message", msg);
                    notifyListeners("syncProgress", p);
                }

                @JavascriptInterface
                public void onSuccess(String jsonStr) {
                    if (isResolved) return;
                    isResolved = true;
                    getActivity().runOnUiThread(() -> {
                        dialog.dismiss();
                        resolveWithJson(call, jsonStr);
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
                                injectFetchScript(view, dsUserId, csrfToken, true);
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

    @PluginMethod
    public void silentSync(PluginCall call) {
        CookieManager cookieManager = CookieManager.getInstance();
        String cookies = cookieManager.getCookie("https://www.instagram.com");
        if (cookies == null || !cookies.contains("sessionid=") || !cookies.contains("ds_user_id=")) {
            call.reject("NEED_LOGIN");
            return;
        }

        String dsUserId = extractCookie(cookies, "ds_user_id");
        String csrfToken = extractCookie(cookies, "csrftoken");
        if (dsUserId.isEmpty() || csrfToken.isEmpty()) {
            call.reject("NEED_LOGIN");
            return;
        }

        isFetching = false;
        isResolved = false;

        getActivity().runOnUiThread(() -> {
            ViewGroup rootView = (ViewGroup) getActivity().findViewById(android.R.id.content);
            WebView hiddenWebView = new WebView(getActivity());
            hiddenWebView.setLayoutParams(new ViewGroup.LayoutParams(1, 1));
            hiddenWebView.setVisibility(View.INVISIBLE);

            setupWebView(hiddenWebView);
            cookieManager.setAcceptCookie(true);
            cookieManager.setAcceptThirdPartyCookies(hiddenWebView, true);

            Runnable cleanup = () -> {
                try {
                    rootView.removeView(hiddenWebView);
                    hiddenWebView.destroy();
                } catch (Exception ignored) {}
            };

            hiddenWebView.addJavascriptInterface(new Object() {
                @JavascriptInterface
                public void onProgress(String msg) {
                    JSObject p = new JSObject();
                    p.put("message", msg);
                    notifyListeners("syncProgress", p);
                }

                @JavascriptInterface
                public void onSuccess(String jsonStr) {
                    if (isResolved) return;
                    isResolved = true;
                    getActivity().runOnUiThread(() -> {
                        cleanup.run();
                        resolveWithJson(call, jsonStr);
                    });
                }

                @JavascriptInterface
                public void onError(String errMsg) {
                    if (isResolved) return;
                    isResolved = true;
                    getActivity().runOnUiThread(() -> {
                        cleanup.run();
                        call.reject(errMsg);
                    });
                }
            }, "IgBridge");

            hiddenWebView.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    super.onPageFinished(view, url);
                    if (isFetching || isResolved) return;

                    if (url != null && url.contains("/accounts/login")) {
                        isResolved = true;
                        cleanup.run();
                        call.reject("NEED_LOGIN");
                        return;
                    }

                    isFetching = true;
                    new Handler(Looper.getMainLooper()).postDelayed(() -> {
                        injectFetchScript(view, dsUserId, csrfToken, false);
                    }, 1200);
                }
            });

            rootView.addView(hiddenWebView);
            hiddenWebView.loadUrl("https://www.instagram.com/");
        });
    }

    private void setupWebView(WebView webView) {
        WebSettings settings = webView.getSettings();
        settings.setJavaScriptEnabled(true);
        settings.setDomStorageEnabled(true);
        settings.setDatabaseEnabled(true);
    }

    private void resolveWithJson(PluginCall call, String jsonStr) {
        try {
            JSONObject obj = new JSONObject(jsonStr);
            JSONArray f1 = obj.optJSONArray("followers");
            JSONArray f2 = obj.optJSONArray("following");
            JSONArray postsArr = obj.optJSONArray("posts");

            JSArray jsF1 = new JSArray();
            if (f1 != null) {
                for (int i = 0; i < f1.length(); i++) jsF1.put(f1.getString(i));
            }
            JSArray jsF2 = new JSArray();
            if (f2 != null) {
                for (int i = 0; i < f2.length(); i++) jsF2.put(f2.getString(i));
            }
            JSArray jsPosts = new JSArray();
            if (postsArr != null) {
                for (int i = 0; i < postsArr.length(); i++) {
                    JSONObject p = postsArr.optJSONObject(i);
                    if (p != null) {
                        JSObject jp = new JSObject();
                        jp.put("code", p.optString("code", ""));
                        jp.put("likes", p.optInt("likes", 0));
                        jp.put("comments", p.optInt("comments", 0));
                        jp.put("views", p.optInt("views", 0));
                        jp.put("isVideo", p.optBoolean("isVideo", false));
                        jp.put("caption", p.optString("caption", ""));
                        jp.put("takenAt", p.optLong("takenAt", 0));
                        jsPosts.put(jp);
                    }
                }
            }

            JSObject ret = new JSObject();
            ret.put("followers", jsF1);
            ret.put("following", jsF2);
            ret.put("posts", jsPosts);
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("Parse error: " + e.getMessage());
        }
    }

    private void injectFetchScript(WebView view, String userId, String csrfToken, boolean showOverlay) {
        String overlayCode = showOverlay ?
                "  var ov = document.createElement('div');" +
                "  ov.id = 'ut-overlay';" +
                "  ov.style.cssText = 'position:fixed;inset:0;z-index:999999;background:rgba(9,13,22,0.96);color:#f8fafc;display:flex;flex-direction:column;align-items:center;justify-content:center;font-family:sans-serif;text-align:center;padding:24px;direction:rtl;';" +
                "  ov.innerHTML = '<div style=\"font-size:2.2rem;margin-bottom:12px;\">⏳</div><h3 style=\"margin:0 0 8px;color:#38bdf8;\">در حال همگام‌سازی...</h3><p id=\"ut-msg\" style=\"margin:0;color:#cbd5e1;font-size:14px;line-height:1.7;\">در حال دریافت اطلاعات پیج...</p>';" +
                "  document.body.appendChild(ov);"
                : "";

        String js = "(async function() {" +
                "try {" +
                overlayCode +
                "  function report(t) {" +
                "    var el = document.getElementById('ut-msg');" +
                "    if (el) el.innerText = t;" +
                "    try { IgBridge.onProgress(t); } catch(e) {}" +
                "  }" +
                "  function sleep(ms){ return new Promise(function(r){ setTimeout(r, ms); }); }" +
                "  function randDelay(min, max){ return Math.floor(Math.random() * (max - min + 1)) + min; }" +
                "  var headers = {" +
                "    'X-IG-App-ID': '936619743392459'," +
                "    'X-CSRFToken': '" + csrfToken + "'," +
                "    'X-Requested-With': 'XMLHttpRequest'" +
                "  };" +
                "  async function fetchList(type) {" +
                "    var users = [];" +
                "    var maxId = '';" +
                "    var page = 0;" +
                "    var retries = 0;" +
                "    while (page < 100) {" +
                "      var url = '/api/v1/friendships/' + '" + userId + "' + '/' + type + '/?count=50' + (maxId ? '&max_id=' + encodeURIComponent(maxId) : '');" +
                "      var res = await fetch(url, { method: 'GET', credentials: 'include', headers: headers });" +
                "      if (res.status === 401 || res.status === 403) throw new Error('NEED_LOGIN');" +
                "      if (res.status === 429) {" +
                "        if (retries < 2) {" +
                "          retries++;" +
                "          report('محدودیت موقت اینستاگرام؛ صبر ۱۰ ثانیه‌ای (تلاش ' + retries + ' از ۲)...');" +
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
                "      report('در حال دریافت ' + (type === 'followers' ? 'فالوورها' : 'فالوینگ‌ها') + ': ' + users.length + ' نفر...');" +
                "      maxId = data.next_max_id;" +
                "      page++;" +
                "      if (!maxId) break;" +
                "      await sleep(randDelay(1800, 3500));" +
                "    }" +
                "    return Array.from(new Set(users));" +
                "  }" +
                "  function pushEdges(edges, out) {" +
                "    if (!edges || !edges.length) return;" +
                "    edges.forEach(function(ed) {" +
                "      var n = ed.node;" +
                "      if (!n) return;" +
                "      var capEdge = n.edge_media_to_caption && n.edge_media_to_caption.edges && n.edge_media_to_caption.edges[0];" +
                "      var cap = (capEdge && capEdge.node && capEdge.node.text) ? String(capEdge.node.text).replace(/\\s+/g, ' ').slice(0, 65) : '';" +
                "      out.push({" +
                "        code: n.shortcode || ''," +
                "        likes: (n.edge_liked_by && n.edge_liked_by.count) || (n.edge_media_preview_like && n.edge_media_preview_like.count) || 0," +
                "        comments: (n.edge_media_to_comment && n.edge_media_to_comment.count) || 0," +
                "        views: n.video_view_count || 0," +
                "        isVideo: !!n.is_video," +
                "        caption: cap," +
                "        takenAt: n.taken_at_timestamp || 0" +
                "      });" +
                "    });" +
                "  }" +
                "  async function findUsername(dbg) {" +
                "    try {" +
                "      var r1 = await fetch('/api/v1/users/' + '" + userId + "' + '/info/', { method: 'GET', credentials: 'include', headers: headers });" +
                "      dbg.push('INFO:' + r1.status);" +
                "      if (r1.ok) { var d1 = await r1.json(); if (d1 && d1.user && d1.user.username) return d1.user.username; }" +
                "    } catch(e) {}" +
                "    try {" +
                "      var r2 = await fetch('/api/v1/accounts/current_user/?edit=true', { method: 'GET', credentials: 'include', headers: headers });" +
                "      dbg.push('CURR:' + r2.status);" +
                "      if (r2.ok) { var d2 = await r2.json(); if (d2 && d2.user && d2.user.username) return d2.user.username; }" +
                "    } catch(e) {}" +
                "    try {" +
                "      var html = document.documentElement.innerHTML || '';" +
                "      var m1 = html.match(/\"username\":\"([a-zA-Z0-9._]+)\"[^}]{0,120}\"id\":\"" + userId + "\"/);" +
                "      if (m1 && m1[1]) return m1[1];" +
                "      var m2 = html.match(/\"id\":\"" + userId + "\"[^}]{0,120}\"username\":\"([a-zA-Z0-9._]+)\"/);" +
                "      if (m2 && m2[1]) return m2[1];" +
                "      var m3 = html.match(/\"viewer\":\\{[^}]{0,200}\"username\":\"([a-zA-Z0-9._]+)\"/);" +
                "      if (m3 && m3[1]) return m3[1];" +
                "    } catch(e) {}" +
                "    return '';" +
                "  }" +
                "  async function fetchPosts() {" +
                "    var out = [];" +
                "    var dbg = [];" +
                "    try {" +
                "      report('در حال دریافت و تحلیل پست‌های اخیر...');" +
                "      var uname = await findUsername(dbg);" +
                "      dbg.push('U:' + (uname || 'empty'));" +
                "      if (uname) {" +
                "        var rp = await fetch('/api/v1/users/web_profile_info/?username=' + encodeURIComponent(uname), { method: 'GET', credentials: 'include', headers: headers });" +
                "        dbg.push('PROF:' + rp.status);" +
                "        if (rp.ok) {" +
                "          var dp = await rp.json();" +
                "          var edges = dp && dp.data && dp.data.user && dp.data.user.edge_owner_to_timeline_media && dp.data.user.edge_owner_to_timeline_media.edges;" +
                "          dbg.push('PROF_len:' + (edges ? edges.length : 'null'));" +
                "          pushEdges(edges, out);" +
                "        }" +
                "        if (!out.length) {" +
                "          var ru = await fetch('/api/v1/feed/user/' + encodeURIComponent(uname) + '/username/?count=12', { method: 'GET', credentials: 'include', headers: headers });" +
                "          dbg.push('UFEED:' + ru.status);" +
                "          if (ru.ok) {" +
                "            var du = await ru.json();" +
                "            dbg.push('UFEED_len:' + (du && du.items ? du.items.length : 'null'));" +
                "            if (du && du.items && du.items.length) {" +
                "              du.items.forEach(function(it) {" +
                "                var cap = (it.caption && it.caption.text) ? String(it.caption.text).replace(/\\s+/g, ' ').slice(0, 65) : '';" +
                "                out.push({ code: it.code || '', likes: it.like_count || 0, comments: it.comment_count || 0, views: it.play_count || it.view_count || 0, isVideo: it.media_type === 2, caption: cap, takenAt: it.taken_at || 0 });" +
                "              });" +
                "            }" +
                "          }" +
                "        }" +
                "      }" +
                "    } catch(e) { dbg.push('ERR:' + (e && e.message ? e.message : String(e))); }" +
                "    if (!out.length) {" +
                "      out.push({ code: '', likes: 0, comments: 0, views: 0, isVideo: false, caption: 'DEBUG => ' + dbg.join(' | '), takenAt: 0 });" +
                "    }" +
                "    return out;" +
                "  }" +
                "  report('در حال اتصال در پس‌زمینه...');" +
                "  var f1 = await fetchList('followers');" +
                "  await sleep(randDelay(1800, 3000));" +
                "  var f2 = await fetchList('following');" +
                "  await sleep(randDelay(1200, 2200));" +
                "  var posts = await fetchPosts();" +
                "  IgBridge.onSuccess(JSON.stringify({ followers: f1, following: f2, posts: posts }));" +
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
