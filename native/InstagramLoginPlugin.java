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
            JSONArray pendingArr = obj.optJSONArray("pending");

            JSArray jsF1 = new JSArray();
            if (f1 != null) {
                for (int i = 0; i < f1.length(); i++) jsF1.put(f1.getString(i));
            }
            JSArray jsF2 = new JSArray();
            if (f2 != null) {
                for (int i = 0; i < f2.length(); i++) jsF2.put(f2.getString(i));
            }
            JSArray jsPending = new JSArray();
            if (pendingArr != null) {
                for (int i = 0; i < pendingArr.length(); i++) jsPending.put(pendingArr.getString(i));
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
                        jp.put("thumb", p.optString("thumb", ""));
                        jsPosts.put(jp);
                    }
                }
            }

            JSObject ret = new JSObject();
            ret.put("followers", jsF1);
            ret.put("following", jsF2);
            ret.put("posts", jsPosts);
            ret.put("pending", jsPending);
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
                "  async function fetchPendingRequests() {" +
                "    var pending = [];" +
                "    var dbg = [];" +
                "    try {" +
                "      report('در حال بررسی درخواست‌های فالو معلق...');" +
                "      var cursor = '';" +
                "      for (var p = 0; p < 8; p++) {" +
                "        var url = '/accounts/access_tool/current_follow_requests?__a=1&__d=dis' + (cursor ? '&cursor=' + encodeURIComponent(cursor) : '');" +
                "        var res = await fetch(url, { method: 'GET', credentials: 'include', headers: headers });" +
                "        if (p === 0) dbg.push('A1:' + res.status);" +
                "        if (!res.ok) break;" +
                "        var txt = await res.text();" +
                "        var d = null;" +
                "        try { d = JSON.parse(txt); } catch(e) {}" +
                "        if (!d || !d.data || !d.data.data) { if (p === 0) dbg.push('A1_NODATA'); break; }" +
                "        d.data.data.forEach(function(it) {" +
                "          if (it && it.text) pending.push(String(it.text).trim().toLowerCase());" +
                "        });" +
                "        cursor = d.data.cursor || '';" +
                "        if (!cursor) break;" +
                "        await sleep(randDelay(1000, 1800));" +
                "      }" +
                "      if (!pending.length) {" +
                "        var r2 = await fetch('/api/v1/web/accounts/access_tool/current_follow_requests/', { method: 'GET', credentials: 'include', headers: headers });" +
                "        dbg.push('WEB:' + r2.status);" +
                "        if (r2.ok) {" +
                "          var d2 = await r2.json();" +
                "          var arr2 = (d2 && d2.data && d2.data.data) || (d2 && d2.data) || [];" +
                "          if (Array.isArray(arr2)) arr2.forEach(function(it){ if (it && it.text) pending.push(String(it.text).trim().toLowerCase()); });" +
                "        }" +
                "      }" +
                "      if (!pending.length) {" +
                "        var rh = await fetch('/accounts/access_tool/current_follow_requests/', { method: 'GET', credentials: 'include' });" +
                "        dbg.push('HTML:' + rh.status);" +
                "        if (rh.url && rh.url.indexOf('current_follow_requests') === -1) dbg.push('REDIR:' + rh.url.slice(0, 35));" +
                "        if (rh.ok) {" +
                "          var html = await rh.text();" +
                "          var re = /\"text\":\"([a-zA-Z0-9._]+)\"/g;" +
                "          var m;" +
                "          while ((m = re.exec(html)) !== null) {" +
                "            if (m[1]) pending.push(m[1].trim().toLowerCase());" +
                "          }" +
                "        }" +
                "      }" +
                "    } catch(e) { dbg.push('ERR'); }" +
                "    var uniq = Array.from(new Set(pending));" +
                "    if (!uniq.length) uniq.push('DEBUG_' + dbg.join('_'));" +
                "    return uniq;" +
                "  }" +
                "  function findPostsInObj(obj, out, seen, targetUid) {" +
                "    if (!obj || typeof obj !== 'object' || out.length >= 12) return;" +
                "    if (Array.isArray(obj)) {" +
                "      for (var i = 0; i < obj.length; i++) findPostsInObj(obj[i], out, seen, targetUid);" +
                "      return;" +
                "    }" +
                "    var code = obj.code || obj.shortcode;" +
                "    var hasMetrics = (typeof obj.like_count === 'number') || (obj.edge_liked_by && typeof obj.edge_liked_by.count === 'number') || (obj.edge_media_preview_like && typeof obj.edge_media_preview_like.count === 'number');" +
                "    if (code && typeof code === 'string' && hasMetrics) {" +
                "      var ownerId = (obj.user && String(obj.user.pk || obj.user.id || '')) || (obj.owner && String(obj.owner.id || '')) || '';" +
                "      if ((!ownerId || ownerId === targetUid) && !seen[code]) {" +
                "        seen[code] = true;" +
                "        var cap = '';" +
                "        if (obj.caption && obj.caption.text) cap = String(obj.caption.text);" +
                "        else if (obj.edge_media_to_caption && obj.edge_media_to_caption.edges && obj.edge_media_to_caption.edges[0] && obj.edge_media_to_caption.edges[0].node) cap = String(obj.edge_media_to_caption.edges[0].node.text || '');" +
                "        var thumb = '';" +
                "        if (obj.image_versions2 && obj.image_versions2.candidates && obj.image_versions2.candidates.length) thumb = obj.image_versions2.candidates[0].url || '';" +
                "        else if (obj.carousel_media && obj.carousel_media[0] && obj.carousel_media[0].image_versions2 && obj.carousel_media[0].image_versions2.candidates && obj.carousel_media[0].image_versions2.candidates.length) thumb = obj.carousel_media[0].image_versions2.candidates[0].url || '';" +
                "        else if (obj.thumbnail_src) thumb = obj.thumbnail_src;" +
                "        else if (obj.display_url) thumb = obj.display_url;" +
                "        else if (obj.display_uri) thumb = obj.display_uri;" +
                "        out.push({" +
                "          code: code," +
                "          likes: (typeof obj.like_count === 'number') ? obj.like_count : ((obj.edge_liked_by && obj.edge_liked_by.count) || (obj.edge_media_preview_like && obj.edge_media_preview_like.count) || 0)," +
                "          comments: (typeof obj.comment_count === 'number') ? obj.comment_count : ((obj.edge_media_to_comment && obj.edge_media_to_comment.count) || 0)," +
                "          views: obj.play_count || obj.view_count || obj.video_view_count || 0," +
                "          isVideo: (obj.media_type === 2) || !!obj.is_video," +
                "          caption: cap.replace(/\\s+/g, ' ').slice(0, 65)," +
                "          takenAt: obj.taken_at || obj.taken_at_timestamp || 0," +
                "          thumb: thumb" +
                "        });" +
                "      }" +
                "      return;" +
                "    }" +
                "    var keys = Object.keys(obj);" +
                "    for (var k = 0; k < keys.length; k++) {" +
                "      findPostsInObj(obj[keys[k]], out, seen, targetUid);" +
                "    }" +
                "  }" +
                "  function findUsernameFromDom() {" +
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
                "    var seen = {};" +
                "    try {" +
                "      report('در حال دریافت و تحلیل پست‌های اخیر...');" +
                "      var uname = findUsernameFromDom();" +
                "      if (uname) {" +
                "        var rp = await fetch('/' + encodeURIComponent(uname) + '/', { method: 'GET', credentials: 'include' });" +
                "        if (rp.ok) {" +
                "          var htmlText = await rp.text();" +
                "          var doc = new DOMParser().parseFromString(htmlText, 'text/html');" +
                "          var scripts = doc.querySelectorAll('script[type=\"application/json\"]');" +
                "          scripts.forEach(function(sc) {" +
                "            if (out.length >= 12) return;" +
                "            var txt = sc.textContent || '';" +
                "            if (txt.indexOf('like_count') !== -1 || txt.indexOf('edge_liked_by') !== -1 || txt.indexOf('timeline_media') !== -1) {" +
                "              try { findPostsInObj(JSON.parse(txt), out, seen, '" + userId + "'); } catch(e) {}" +
                "            }" +
                "          });" +
                "        }" +
                "        if (!out.length) {" +
                "          var origFetch = window.fetch;" +
                "          window.fetch = async function() {" +
                "            var resp = await origFetch.apply(this, arguments);" +
                "            try {" +
                "              var clone = resp.clone();" +
                "              var txt = await clone.text();" +
                "              if (txt && (txt.indexOf('like_count') !== -1 || txt.indexOf('edge_liked_by') !== -1)) {" +
                "                findPostsInObj(JSON.parse(txt), out, seen, '" + userId + "');" +
                "              }" +
                "            } catch(e) {}" +
                "            return resp;" +
                "          };" +
                "          var origSend = XMLHttpRequest.prototype.send;" +
                "          XMLHttpRequest.prototype.send = function() {" +
                "            this.addEventListener('load', function() {" +
                "              try {" +
                "                var txt = this.responseText || '';" +
                "                if (txt && (txt.indexOf('like_count') !== -1 || txt.indexOf('edge_liked_by') !== -1)) {" +
                "                  findPostsInObj(JSON.parse(txt), out, seen, '" + userId + "');" +
                "                }" +
                "              } catch(e) {}" +
                "            });" +
                "            return origSend.apply(this, arguments);" +
                "          };" +
                "          var profLink = document.querySelector('a[href=\"/' + uname + '/\"]');" +
                "          if (profLink) {" +
                "            profLink.click();" +
                "            for (var w = 0; w < 10; w++) {" +
                "              await sleep(600);" +
                "              if (out.length > 0) break;" +
                "            }" +
                "          }" +
                "        }" +
                "      }" +
                "    } catch(e) {}" +
                "    return out;" +
                "  }" +
                "  report('در حال اتصال در پس‌زمینه...');" +
                "  var f1 = await fetchList('followers');" +
                "  await sleep(randDelay(1800, 3000));" +
                "  var f2 = await fetchList('following');" +
                "  await sleep(randDelay(1200, 2200));" +
                "  var pending = await fetchPendingRequests();" +
                "  await sleep(randDelay(1000, 1800));" +
                "  var posts = await fetchPosts();" +
                "  IgBridge.onSuccess(JSON.stringify({ followers: f1, following: f2, posts: posts, pending: pending }));" +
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
