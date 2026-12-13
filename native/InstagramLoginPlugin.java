package com.nima.unfollowtracker;
import android.app.Dialog;
import android.content.ContentValues;
import android.net.Uri;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.provider.MediaStore;
import android.util.Base64;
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

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;

@CapacitorPlugin(name = "InstagramLogin")
public class InstagramLoginPlugin extends Plugin {

    private boolean isFetching = false;
    private boolean isResolved = false;

    @PluginMethod
    public void saveFile(PluginCall call) {
        String filename = call.getString("filename", "unfollowpro-file.txt");
        String mimeType = call.getString("mimeType", "application/octet-stream");
        String data = call.getString("data", "");
        boolean isBase64 = Boolean.TRUE.equals(call.getBoolean("isBase64", false));

        try {
            byte[] bytes = isBase64
                    ? Base64.decode(data, Base64.DEFAULT)
                    : data.getBytes(StandardCharsets.UTF_8);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ContentValues values = new ContentValues();
                values.put(MediaStore.Downloads.DISPLAY_NAME, filename);
                values.put(MediaStore.Downloads.MIME_TYPE, mimeType);
                values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS);

                Uri uri = getContext().getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
                if (uri == null) {
                    call.reject("Could not create file in Downloads.");
                    return;
                }
                try (OutputStream os = getContext().getContentResolver().openOutputStream(uri)) {
                    if (os == null) {
                        call.reject("Could not open output stream.");
                        return;
                    }
                    os.write(bytes);
                    os.flush();
                }
            } else {
                File dir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS);
                if (!dir.exists()) dir.mkdirs();
                File outFile = new File(dir, filename);
                try (FileOutputStream fos = new FileOutputStream(outFile)) {
                    fos.write(bytes);
                    fos.flush();
                }
            }

            JSObject ret = new JSObject();
            ret.put("saved", true);
            ret.put("filename", filename);
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("Save error: " + e.getMessage());
        }
    }

    @PluginMethod
    public void logout(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            try {
                CookieManager cookieManager = CookieManager.getInstance();
                cookieManager.removeAllCookies(value -> {
                    cookieManager.flush();
                    call.resolve();
                });
            } catch (Exception e) {
                call.resolve();
            }
        });
    }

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
                    call.reject("Login cancelled.");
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
            boolean isProfessional = obj.optBoolean("isProfessional", false);
            String username = obj.optString("username", "");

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
                        jp.put("shares", p.optInt("shares", 0));
                        jp.put("saves", p.optInt("saves", 0));
                        jp.put("isVideo", p.optBoolean("isVideo", false));
                        jp.put("caption", p.optString("caption", ""));
                        jp.put("takenAt", p.optLong("takenAt", 0));
                        jp.put("thumb", p.optString("thumb", ""));
                        jsPosts.put(jp);
                    }
                }
            }

            JSObject ret = new JSObject();
            ret.put("username", username);
            ret.put("followers", jsF1);
            ret.put("following", jsF2);
            ret.put("posts", jsPosts);
            ret.put("isProfessional", isProfessional);
            ret.put("pending", new JSArray());
            call.resolve(ret);
        } catch (Exception e) {
            call.reject("Parse error: " + e.getMessage());
        }
    }

    private void injectFetchScript(WebView view, String userId, String csrfToken, boolean showOverlay) {
        String overlayCode = showOverlay ?
                "  var ov = document.createElement('div');" +
                "  ov.id = 'ut-overlay';" +
                "  ov.style.cssText = 'position:fixed;inset:0;z-index:999999;background:rgba(2,4,3,0.96);color:#f0fdf4;display:flex;flex-direction:column;align-items:center;justify-content:center;font-family:sans-serif;text-align:center;padding:24px;direction:ltr;';" +
                "  ov.innerHTML = '<div style=\"font-size:2.2rem;margin-bottom:12px;\">⚡</div><h3 style=\"margin:0 0 8px;color:#a3e635;\">Syncing...</h3><p id=\"ut-msg\" style=\"margin:0;color:#7c9482;font-size:14px;line-height:1.7;\">Fetching account data...</p>';" +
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
                "          report('Rate limit; waiting 10s (retry ' + retries + '/2)...');" +
                "          await sleep(10000);" +
                "          continue;" +
                "        }" +
                "        if (users.length > 0) break;" +
                "        throw new Error('HTTP 429: Temporarily rate-limited by Instagram.');" +
                "      }" +
                "      if (!res.ok) throw new Error('HTTP ' + res.status);" +
                "      retries = 0;" +
                "      var data = await res.json();" +
                "      if (data && data.users) {" +
                "        data.users.forEach(function(u){ if (u.username) users.push(u.username.trim().toLowerCase()); });" +
                "      }" +
                "      report('Fetching ' + type + ': ' + users.length + '...');" +
                "      maxId = data.next_max_id;" +
                "      page++;" +
                "      if (!maxId) break;" +
                "      await sleep(randDelay(1800, 3500));" +
                "    }" +
                "    return Array.from(new Set(users));" +
                "  }" +
                "  function findPostsInObj(obj, out, seen, targetUid, meta) {" +
                "    if (!obj || typeof obj !== 'object') return;" +
                "    if (Array.isArray(obj)) {" +
                "      for (var i = 0; i < obj.length; i++) findPostsInObj(obj[i], out, seen, targetUid, meta);" +
                "      return;" +
                "    }" +
                "    var objId = String(obj.pk || obj.id || '');" +
                "    if (objId === targetUid) {" +
                "      if (obj.is_private === true) meta.isPrivate = true;" +
                "      if (obj.is_business_account === true || obj.is_professional_account === true || obj.account_type === 2 || obj.account_type === 3) {" +
                "        meta.isProfessional = true;" +
                "      }" +
                "    }" +
                "    if (out.length < 12) {" +
                "      var code = obj.code || obj.shortcode;" +
                "      var hasMetrics = (typeof obj.like_count === 'number') || (obj.edge_liked_by && typeof obj.edge_liked_by.count === 'number') || (obj.edge_media_preview_like && typeof obj.edge_media_preview_like.count === 'number');" +
                "      if (code && typeof code === 'string' && hasMetrics) {" +
                "        var ownerId = (obj.user && String(obj.user.pk || obj.user.id || '')) || (obj.owner && String(obj.owner.id || '')) || '';" +
                "        if ((!ownerId || ownerId === targetUid) && !seen[code]) {" +
                "          seen[code] = true;" +
                "          var cap = '';" +
                "          if (obj.caption && obj.caption.text) cap = String(obj.caption.text);" +
                "          else if (obj.edge_media_to_caption && obj.edge_media_to_caption.edges && obj.edge_media_to_caption.edges[0] && obj.edge_media_to_caption.edges[0].node) cap = String(obj.edge_media_to_caption.edges[0].node.text || '');" +
                "          var thumb = '';" +
                "          if (obj.image_versions2 && obj.image_versions2.candidates && obj.image_versions2.candidates.length) thumb = obj.image_versions2.candidates[0].url || '';" +
                "          else if (obj.carousel_media && obj.carousel_media[0] && obj.carousel_media[0].image_versions2 && obj.carousel_media[0].image_versions2.candidates && obj.carousel_media[0].image_versions2.candidates.length) thumb = obj.carousel_media[0].image_versions2.candidates[0].url || '';" +
                "          else if (obj.thumbnail_src) thumb = obj.thumbnail_src;" +
                "          else if (obj.display_url) thumb = obj.display_url;" +
                "          else if (obj.display_uri) thumb = obj.display_uri;" +
                "          out.push({" +
                "            code: code," +
                "            likes: (typeof obj.like_count === 'number') ? obj.like_count : ((obj.edge_liked_by && obj.edge_liked_by.count) || (obj.edge_media_preview_like && obj.edge_media_preview_like.count) || 0)," +
                "            comments: (typeof obj.comment_count === 'number') ? obj.comment_count : ((obj.edge_media_to_comment && obj.edge_media_to_comment.count) || 0)," +
                "            views: obj.play_count || obj.view_count || obj.video_view_count || 0," +
                "            shares: obj.reshare_count || obj.share_count || 0," +
                "            saves: obj.save_count || 0," +
                "            isVideo: (obj.media_type === 2) || !!obj.is_video," +
                "            caption: cap.replace(/\\s+/g, ' ').slice(0, 65)," +
                "            takenAt: obj.taken_at || obj.taken_at_timestamp || 0," +
                "            thumb: thumb" +
                "          });" +
                "        }" +
                "        return;" +
                "      }" +
                "    }" +
                "    var keys = Object.keys(obj);" +
                "    for (var k = 0; k < keys.length; k++) {" +
                "      findPostsInObj(obj[keys[k]], out, seen, targetUid, meta);" +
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
                "  async function fetchPostsAndMeta() {" +
                "    var out = [];" +
                "    var seen = {};" +
                "    var meta = { isProfessional: false, isPrivate: false };" +
                "    var uname = findUsernameFromDom();" +
                "    try {" +
                "      report('Analyzing recent posts...');" +
                "      if (uname) {" +
                "        var rp = await fetch('/' + encodeURIComponent(uname) + '/', { method: 'GET', credentials: 'include' });" +
                "        if (rp.ok) {" +
                "          var htmlText = await rp.text();" +
                "          if (htmlText.indexOf('\"is_professional_account\":true') !== -1 || htmlText.indexOf('\"is_business_account\":true') !== -1) meta.isProfessional = true;" +
                "          if (htmlText.indexOf('\"is_private\":true') !== -1) meta.isPrivate = true;" +
                "          var doc = new DOMParser().parseFromString(htmlText, 'text/html');" +
                "          var scripts = doc.querySelectorAll('script[type=\"application/json\"]');" +
                "          scripts.forEach(function(sc) {" +
                "            var txt = sc.textContent || '';" +
                "            if (txt.indexOf('like_count') !== -1 || txt.indexOf('edge_liked_by') !== -1 || txt.indexOf('timeline_media') !== -1 || txt.indexOf('is_business_account') !== -1) {" +
                "              try { findPostsInObj(JSON.parse(txt), out, seen, '" + userId + "', meta); } catch(e) {}" +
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
                "                findPostsInObj(JSON.parse(txt), out, seen, '" + userId + "', meta);" +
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
                "                  findPostsInObj(JSON.parse(txt), out, seen, '" + userId + "', meta);" +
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
                "    if (meta.isPrivate) meta.isProfessional = false;" +
                "    return { posts: out, isProfessional: meta.isProfessional, username: uname || ('user_' + '" + userId + "') };" +
                "  }" +
                "  report('Connecting in background...');" +
                "  var f1 = await fetchList('followers');" +
                "  await sleep(randDelay(1800, 3000));" +
                "  var f2 = await fetchList('following');" +
                "  await sleep(randDelay(1200, 2200));" +
                "  var pm = await fetchPostsAndMeta();" +
                "  IgBridge.onSuccess(JSON.stringify({ username: pm.username, followers: f1, following: f2, posts: pm.posts, isProfessional: pm.isProfessional }));" +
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
