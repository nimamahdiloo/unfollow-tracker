package com.nima.unfollowtracker;

import android.app.Dialog;
import android.graphics.Color;
import android.view.ViewGroup;
import android.webkit.CookieManager;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import android.widget.Button;
import android.widget.LinearLayout;

import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

@CapacitorPlugin(name = "InstagramLogin")
public class InstagramLoginPlugin extends Plugin {

    private boolean isResolved = false;

    @PluginMethod
    public void openLogin(PluginCall call) {
        isResolved = false;
        getActivity().runOnUiThread(() -> {
            Dialog dialog = new Dialog(getContext(), android.R.style.Theme_Black_NoTitleBar_Fullscreen);

            LinearLayout layout = new LinearLayout(getContext());
            layout.setOrientation(LinearLayout.VERTICAL);
            layout.setLayoutParams(new ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            ));

            Button closeBtn = new Button(getContext());
            closeBtn.setText("بستن / Close");
            closeBtn.setBackgroundColor(Color.parseColor("#1e293b"));
            closeBtn.setTextColor(Color.WHITE);
            closeBtn.setOnClickListener(v -> {
                dialog.dismiss();
                if (!isResolved) {
                    isResolved = true;
                    call.reject("Login cancelled by user");
                }
            });

            WebView webView = new WebView(getContext());
            webView.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1.0f
            ));

            WebSettings settings = webView.getSettings();
            settings.setJavaScriptEnabled(true);
            settings.setDomStorageEnabled(true);
            settings.setUserAgentString("Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36");

            CookieManager cookieManager = CookieManager.getInstance();
            cookieManager.setAcceptCookie(true);
            cookieManager.setAcceptThirdPartyCookies(webView, true);

            webView.setWebViewClient(new WebViewClient() {
                @Override
                public void onPageFinished(WebView view, String url) {
                    super.onPageFinished(view, url);
                    String cookies = cookieManager.getCookie("https://www.instagram.com");
                    if (cookies != null && cookies.contains("sessionid=") && cookies.contains("ds_user_id=") && !isResolved) {
                        isResolved = true;
                        String dsUserId = extractCookieValue(cookies, "ds_user_id");
                        String csrfToken = extractCookieValue(cookies, "csrftoken");

                        JSObject ret = new JSObject();
                        ret.put("cookie", cookies);
                        ret.put("ds_user_id", dsUserId);
                        ret.put("csrftoken", csrfToken);

                        dialog.dismiss();
                        call.resolve(ret);
                    }
                }
            });

            layout.addView(closeBtn);
            layout.addView(webView);
            dialog.setContentView(layout);
            dialog.setOnCancelListener(d -> {
                if (!isResolved) {
                    isResolved = true;
                    call.reject("Login cancelled");
                }
            });

            webView.loadUrl("https://www.instagram.com/accounts/login/");
            dialog.show();
        });
    }

    @PluginMethod
    public void logout(PluginCall call) {
        getActivity().runOnUiThread(() -> {
            CookieManager.getInstance().removeAllCookies(null);
            CookieManager.getInstance().flush();
            call.resolve();
        });
    }

    private String extractCookieValue(String cookies, String key) {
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
