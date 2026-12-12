package com.nima.unfollowtracker;
<!DOCTYPE html>
<html lang="fa" dir="rtl">
<head>
  <meta charset="UTF-8" />
  <meta name="viewport" content="width=device-width, initial-scale=1.0, maximum-scale=1.0, user-scalable=no" />
  <title>آنفالو یاب هوشمند | UnfollowTracker</title>
  <link rel="preconnect" href="https://fonts.googleapis.com">
  <link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>
  <link href="https://fonts.googleapis.com/css2?family=Vazirmatn:wght@400;500;700;800&display=swap" rel="stylesheet">
  <script defer src="./jszip.min.js"></script>
  <style>
    :root {
      --bg: #090d16;
      --bg-glow: radial-gradient(circle at top right, rgba(56, 189, 248, 0.14), transparent 45%),
                 radial-gradient(circle at bottom left, rgba(244, 63, 94, 0.12), transparent 45%);
      --card: rgba(30, 41, 59, 0.72);
      --card-border: rgba(148, 163, 184, 0.14);
      --card-light: rgba(51, 65, 85, 0.75);
      --primary: #38bdf8;
      --accent: #818cf8;
      --danger: #f43f5e;
      --success: #10b981;
      --warning: #f59e0b;
      --text: #f8fafc;
      --muted: #94a3b8;
      --ig-grad: linear-gradient(135deg, #f09433 0%, #e6683c 25%, #dc2743 50%, #cc2366 75%, #bc1888 100%);
      --blue-grad: linear-gradient(135deg, #38bdf8 0%, #6366f1 100%);
    }
    * {
      box-sizing: border-box;
      font-family: 'Vazirmatn', system-ui, -apple-system, Tahoma, sans-serif;
      -webkit-tap-highlight-color: transparent;
    }
    body {
      margin: 0;
      min-height: 100vh;
      background-color: var(--bg);
      background-image: var(--bg-glow);
      background-attachment: fixed;
      color: var(--text);
      padding-bottom: 92px;
    }
    .container { max-width: 480px; margin: 0 auto; padding: 42px 16px 18px; }

    .top-bar {
      display: flex; justify-content: space-between; align-items: center;
      margin-bottom: 18px; padding: 4px 2px;
    }
    .brand { display: flex; align-items: center; gap: 10px; }
    .brand-icon {
      width: 38px; height: 38px; border-radius: 12px;
      background: var(--blue-grad); display: flex; align-items: center; justify-content: center;
      font-size: 1.2rem; box-shadow: 0 6px 18px rgba(56, 189, 248, 0.25);
    }
    .top-bar h1 { margin: 0; font-size: 1.15rem; font-weight: 800; letter-spacing: -0.3px; }
    .brand-sub { font-size: 0.72rem; color: var(--muted); display: block; margin-top: 1px; }
    .top-actions { display: flex; align-items: center; gap: 8px; }
    .lang-btn, .refresh-btn {
      background: var(--card); color: var(--text); border: 1px solid var(--card-border);
      padding: 7px 12px; border-radius: 12px; font-size: 0.78rem; cursor: pointer;
      font-weight: 700; backdrop-filter: blur(10px); display: flex; align-items: center; gap: 5px;
    }
    .refresh-btn { border-color: rgba(56, 189, 248, 0.35); color: var(--primary); }
    .refresh-btn.spinning { opacity: 0.65; pointer-events: none; }

    .sync-banner {
      background: rgba(56, 189, 248, 0.14);
      border: 1px solid rgba(56, 189, 248, 0.32);
      color: #e0f2fe;
      padding: 11px 14px;
      border-radius: 14px;
      font-size: 0.8rem;
      margin-bottom: 14px;
      display: flex;
      align-items: center;
      gap: 9px;
      backdrop-filter: blur(10px);
    }
    .sync-dot {
      width: 9px; height: 9px; border-radius: 50%;
      background: var(--primary); flex-shrink: 0;
      animation: pulse 1.2s infinite ease-in-out;
    }
    @keyframes pulse { 0%, 100% { opacity: 0.3; transform: scale(0.85); } 50% { opacity: 1; transform: scale(1.15); } }

    .card {
      background: var(--card); border: 1px solid var(--card-border);
      border-radius: 20px; padding: 18px; margin-bottom: 14px;
      backdrop-filter: blur(14px); box-shadow: 0 10px 28px rgba(0, 0, 0, 0.25);
    }
    .card-title { font-size: 0.92rem; font-weight: 700; margin-bottom: 4px; display: block; }
    .card-sub { font-size: 0.76rem; color: var(--muted); margin: 0; line-height: 1.65; }
    .last-sync { text-align: center; font-size: 0.74rem; color: var(--muted); margin: -6px 0 12px; }

    .hero-badge {
      display: inline-block; padding: 5px 12px; border-radius: 999px;
      background: rgba(56, 189, 248, 0.12); color: var(--primary);
      font-size: 0.74rem; font-weight: 700; margin-bottom: 12px;
      border: 1px solid rgba(56, 189, 248, 0.25);
    }
    .hero-title { margin: 0 0 8px; font-size: 1.25rem; font-weight: 800; line-height: 1.5; }
    .hero-desc { color: var(--muted); font-size: 0.85rem; line-height: 1.75; margin: 0 0 18px; }

    .btn {
      width: 100%; padding: 14px 16px; border-radius: 14px; border: none;
      font-size: 0.92rem; font-weight: 700; cursor: pointer;
      display: flex; align-items: center; justify-content: center; gap: 9px;
      margin-bottom: 10px; transition: transform 0.15s ease, opacity 0.15s ease;
    }
    .btn:active { transform: scale(0.98); }
    .btn-primary { background: var(--blue-grad); color: #ffffff; box-shadow: 0 8px 20px rgba(56, 189, 248, 0.25); }
    .btn-login { background: var(--ig-grad); color: #ffffff; box-shadow: 0 8px 20px rgba(220, 39, 67, 0.28); }
    .btn-secondary { background: var(--card-light); color: var(--text); border: 1px solid var(--card-border); }
    .btn-outline { background: transparent; border: 1px dashed rgba(148, 163, 184, 0.35); color: var(--primary); padding: 10px; font-size: 0.82rem; }

    .stats-grid { display: grid; grid-template-columns: repeat(3, 1fr); gap: 10px; margin-bottom: 14px; }
    .stats-grid-2 { display: grid; grid-template-columns: repeat(2, 1fr); gap: 10px; margin: 12px 0; }
    .stat-box {
      background: var(--card); border: 1px solid var(--card-border);
      padding: 14px 8px; border-radius: 18px; text-align: center;
      backdrop-filter: blur(12px);
    }
    .stat-box span { display: block; font-size: 0.72rem; color: var(--muted); margin-bottom: 6px; }
    .stat-box strong { font-size: 1.2rem; font-weight: 800; }
    .highlight { color: var(--danger); }
    .accent-text { color: var(--primary); }
    .success-text { color: var(--success); }

    .flex-row { display: flex; align-items: center; justify-content: space-between; gap: 14px; }
    .ring-wrap { position: relative; width: 76px; height: 76px; flex-shrink: 0; }
    .ring-wrap svg { transform: rotate(-90deg); width: 76px; height: 76px; }
    .ring-bg { fill: none; stroke: rgba(148, 163, 184, 0.15); stroke-width: 7; }
    .ring-fg { fill: none; stroke: var(--success); stroke-width: 7; stroke-linecap: round; transition: stroke-dashoffset 0.6s ease; }
    .ring-val { position: absolute; inset: 0; display: flex; align-items: center; justify-content: center; font-size: 1.2rem; font-weight: 800; color: var(--text); }

    .chart-bars { display: flex; align-items: flex-end; justify-content: space-between; height: 110px; gap: 8px; margin-top: 16px; padding: 0 4px; }
    .bar-col { flex: 1; display: flex; flex-direction: column; align-items: center; gap: 6px; height: 100%; justify-content: flex-end; }
    .bar-fill { width: 100%; max-width: 26px; border-radius: 8px 8px 4px 4px; background: var(--blue-grad); opacity: 0.85; transition: height 0.5s ease; }
    .bar-col.today .bar-fill { background: var(--ig-grad); opacity: 1; }
    .bar-label { font-size: 0.66rem; color: var(--muted); }

    .tabs { display: flex; gap: 7px; overflow-x: auto; padding-bottom: 6px; margin-bottom: 12px; scrollbar-width: none; }
    .tabs::-webkit-scrollbar { display: none; }
    .tab-btn { white-space: nowrap; background: var(--card); color: var(--muted); border: 1px solid var(--card-border); padding: 8px 14px; border-radius: 12px; font-size: 0.78rem; font-weight: 600; cursor: pointer; }
    .tab-btn.active { background: var(--blue-grad); color: #ffffff; border-color: transparent; }
    .search-input { width: 100%; background: var(--card); border: 1px solid var(--card-border); color: var(--text); padding: 12px 14px; border-radius: 14px; margin-bottom: 12px; outline: none; font-size: 0.85rem; }
    .search-input:focus { border-color: var(--primary); }

    .user-item {
      display: flex; justify-content: space-between; align-items: center;
      background: rgba(15, 23, 42, 0.55); border: 1px solid var(--card-border);
      padding: 11px 12px; border-radius: 15px; margin-bottom: 9px;
    }
    .user-left { display: flex; align-items: center; gap: 10px; min-width: 0; }
    .avatar {
      width: 38px; height: 38px; border-radius: 50%; flex-shrink: 0;
      display: flex; align-items: center; justify-content: center;
      font-weight: 800; font-size: 0.9rem; color: #fff; text-transform: uppercase;
    }
    .user-info { display: flex; flex-direction: column; gap: 2px; min-width: 0; }
    .username {
      font-family: ui-monospace, SFMono-Regular, Menlo, monospace;
      font-size: 0.88rem; direction: ltr; text-align: left;
      white-space: nowrap; overflow: hidden; text-overflow: ellipsis; max-width: 170px;
    }
    .badge { font-size: 0.7rem; color: var(--muted); }
    .actions { display: flex; gap: 6px; align-items: center; flex-shrink: 0; }
    .mini-btn { background: var(--card-light); color: var(--text); border: 1px solid var(--card-border); padding: 7px 11px; border-radius: 10px; font-size: 0.74rem; font-weight: 600; cursor: pointer; text-decoration: none; }

    .post-card {
      background: rgba(15, 23, 42, 0.62); border: 1px solid var(--card-border);
      border-radius: 16px; padding: 14px; margin-bottom: 11px;
    }
    .post-top { display: flex; justify-content: space-between; align-items: center; gap: 8px; margin-bottom: 8px; }
    .post-type {
      font-size: 0.72rem; font-weight: 700; padding: 4px 9px; border-radius: 999px;
      background: rgba(56, 189, 248, 0.14); color: var(--primary);
    }
    .post-cap { font-size: 0.82rem; color: var(--text); margin: 0 0 10px; line-height: 1.6; }
    .post-metrics { display: flex; flex-wrap: wrap; gap: 12px; font-size: 0.78rem; color: var(--muted); margin-bottom: 10px; }
    .post-metrics b { color: var(--text); }
    .insight-pill {
      font-size: 0.76rem; padding: 8px 11px; border-radius: 11px; line-height: 1.6;
      background: rgba(16, 185, 129, 0.12); border: 1px solid rgba(16, 185, 129, 0.25); color: #a7f3d0;
    }
    .insight-pill.mid { background: rgba(56, 189, 248, 0.12); border-color: rgba(56, 189, 248, 0.25); color: #bae6fd; }
    .insight-pill.low { background: rgba(245, 158, 11, 0.12); border-color: rgba(245, 158, 11, 0.25); color: #fde68a; }
    .summary-verdict {
      background: rgba(56, 189, 248, 0.1); border: 1px solid rgba(56, 189, 248, 0.24);
      padding: 12px; border-radius: 14px; font-size: 0.82rem; line-height: 1.75; color: #e0f2fe; margin-top: 10px;
    }

    .bottom-nav {
      position: fixed; bottom: 12px; left: 14px; right: 14px; max-width: 452px; margin: 0 auto;
      background: rgba(15, 23, 42, 0.86); border: 1px solid var(--card-border);
      border-radius: 20px; display: flex; justify-content: space-around;
      padding: 10px 6px; z-index: 100; backdrop-filter: blur(18px);
      box-shadow: 0 12px 32px rgba(0, 0, 0, 0.45);
    }
    .nav-item { background: none; border: none; color: var(--muted); font-size: 0.72rem; display: flex; flex-direction: column; align-items: center; gap: 3px; cursor: pointer; padding: 4px 10px; border-radius: 12px; font-weight: 600; }
    .nav-item span:first-child { font-size: 1.15rem; }
    .nav-item.active { color: var(--primary); background: rgba(56, 189, 248, 0.12); }

    .hidden { display: none !important; }
    .status-text { text-align: center; font-size: 0.82rem; color: var(--primary); margin: 10px 0 4px; word-break: break-word; }
    .error-box { color: #fda4af; font-size: 0.76rem; margin-top: 6px; text-align: center; word-break: break-word; }
    .guide-list { font-size: 0.84rem; color: var(--muted); padding-inline-start: 20px; line-height: 1.9; margin: 12px 0 18px; }
    .guide-list b { color: var(--text); }
  </style>
</head>
<body>
  <div class="container">
    <div class="top-bar">
      <div class="brand">
        <div class="brand-icon">📊</div>
        <div>
          <h1 id="appTitle">آنفالو یاب هوشمند</h1>
          <span class="brand-sub" id="appSub">تحلیلگر امن و دقیق اینستاگرام</span>
        </div>
      </div>
      <div class="top-actions">
        <button class="refresh-btn hidden" onclick="refreshData()" id="refreshBtn" title="بروزرسانی">🔄</button>
        <button class="lang-btn" onclick="toggleLang()" id="langBtn">EN</button>
      </div>
    </div>

    <div id="syncBanner" class="sync-banner hidden">
      <span class="sync-dot"></span>
      <span id="syncBannerText">در حال همگام‌سازی در پس‌زمینه...</span>
    </div>

    <div id="onboardingView" class="card">
      <span class="hero-badge" id="heroBadge">🛡️ بدون نیاز به رمز در روش امن</span>
      <h2 class="hero-title" id="heroTitle">کنترل کامل فالوورها و آنفالورها</h2>
      <p class="hero-desc" id="welcomeText">
        با اکانت اینستاگرام خود وارد شوید یا فایل ZIP خروجی را آپلود کنید تا لیست دقیق کسانی که فالوتان نکرده‌اند را ببینید.
      </p>
      <button class="btn btn-login" onclick="startInstagramLogin()" id="loginBtn">
        🔐 ورود خودکار با اینستاگرام (WebView)
      </button>
      <label class="btn btn-primary">
        <span id="uploadLabel">📁 آپلود فایل ZIP اینستاگرام (روش امن)</span>
        <input type="file" accept=".zip" onchange="handleZipUpload(event)" hidden />
      </label>
      <button class="btn btn-secondary" onclick="loadDemoData()" id="demoBtn">▶ مشاهده با داده‌های نمونه (دمو)</button>
      <div id="statusMsg" class="status-text"></div>
      <div id="errorBox" class="error-box"></div>
    </div>

    <div id="mainApp" class="hidden">
      <div id="lastSyncText" class="last-sync"></div>

      <div id="sec-dashboard">
        <div class="stats-grid">
          <div class="stat-box"><span data-i18n="followers">فالوورها</span><strong id="statFollowers" class="accent-text">0</strong></div>
          <div class="stat-box"><span data-i18n="following">فالوینگ‌ها</span><strong id="statFollowing">0</strong></div>
          <div class="stat-box"><span data-i18n="notBack">فالوت نکردند</span><strong id="statNotBack" class="highlight">0</strong></div>
        </div>

        <div class="card flex-row">
          <div>
            <strong class="card-title" data-i18n="healthTitle">نمره سلامت پیج</strong>
            <p class="card-sub" data-i18n="healthDesc">بر اساس نسبت فالوور به فالوینگ و پایداری</p>
          </div>
          <div class="ring-wrap">
            <svg viewBox="0 0 80 80">
              <circle class="ring-bg" cx="40" cy="40" r="33"></circle>
              <circle class="ring-fg" id="healthRing" cx="40" cy="40" r="33" stroke-dasharray="207.3" stroke-dashoffset="40"></circle>
            </svg>
            <div class="ring-val" id="healthScore">84</div>
          </div>
        </div>

        <div class="card">
          <strong class="card-title" data-i18n="growthTitle">📈 روند فعالیت ۷ روز اخیر</strong>
          <p class="card-sub" data-i18n="growthDesc">نمایش الگوی تغییرات فالوورها</p>
          <div class="chart-bars" id="growthChart"></div>
        </div>

        <div class="card">
          <strong class="card-title" data-i18n="newUnfollowersTitle">🚨 آنفالورهای جدید (نسبت به اسکن قبل)</strong>
          <div id="dashNewUnfollowers" style="margin-top: 12px;"></div>
        </div>
      </div>

      <div id="sec-relations" class="hidden">
        <div class="tabs">
          <button class="tab-btn active" onclick="setRelTab('notBack', this)" data-i18n="tabNotBack">فالوت نکردند</button>
          <button class="tab-btn" onclick="setRelTab('fans', this)" data-i18n="tabFans">طرفداران</button>
          <button class="tab-btn" onclick="setRelTab('mutuals', this)" data-i18n="tabMutuals">متقابل</button>
          <button class="tab-btn" onclick="setRelTab('whitelist', this)" data-i18n="tabWhitelist">لیست سفید</button>
        </div>
        <input type="text" id="searchInput" class="search-input" placeholder="جستجوی نام کاربری..." oninput="renderRelList()" />
        <button class="btn btn-outline" onclick="exportCSV()" data-i18n="exportCsv">⬇ دانلود خروجی CSV</button>
        <div id="relList"></div>
      </div>

      <div id="sec-engagement" class="hidden">
        <div class="card">
          <strong class="card-title" data-i18n="contentTitle">⚡ تحلیل محتوا به زبان ساده</strong>
          <p class="card-sub" data-i18n="contentSub">خلاصه عملکرد ۱۲ پست و ریلز اخیر پیج شما بدون نمودارهای پیچیده</p>
          <div id="contentSummary"></div>
        </div>
        <div class="card">
          <strong class="card-title" data-i18n="recentPostsTitle">🎬 پست‌ها و ریلزهای اخیر</strong>
          <div id="postsList" style="margin-top: 12px;"></div>
        </div>
      </div>

      <div id="sec-guide" class="hidden">
        <div class="card">
          <strong class="card-title" data-i18n="guideTitle">📖 راهنمای دریافت فایل ZIP از اینستاگرام</strong>
          <ol class="guide-list">
            <li>وارد تنظیمات اینستاگرام و بخش <b>Accounts Center</b> شوید.</li>
            <li>گزینه <b>Your information and permissions</b> را انتخاب کنید.</li>
            <li>روی <b>Export your information</b> بزنید و گزینه <b>Export to device</b> را انتخاب کنید.</li>
            <li>فقط تیک <b>Followers and following</b> را بزنید.</li>
            <li>بازه زمانی را روی <b>All time</b> و فرمت را حتماً روی <b>JSON</b> بگذارید و دانلود کنید.</li>
          </ol>
          <button class="btn btn-primary" onclick="resetApp()" data-i18n="uploadNew">آپلود فایل جدید / بازگشت به شروع</button>
        </div>
      </div>
    </div>
  </div>

  <nav id="bottomNav" class="bottom-nav hidden">
    <button class="nav-item active" onclick="switchNav('dashboard', this)"><span>📊</span><span data-i18n="navDash">داشبورد</span></button>
    <button class="nav-item" onclick="switchNav('relations', this)"><span>👥</span><span data-i18n="navRel">روابط</span></button>
    <button class="nav-item" onclick="switchNav('engagement', this)"><span>⚡</span><span data-i18n="navEng">محتوا</span></button>
    <button class="nav-item" onclick="switchNav('guide', this)"><span>📖</span><span data-i18n="navGuide">راهنما</span></button>
  </nav>

  <script>
    window.onerror = function(msg) {
      var box = document.getElementById('errorBox');
      if (box) box.innerText = 'Error: ' + msg;
    };

    var lang = 'fa';
    var followers = [];
    var following = [];
    var posts = [];
    var newUnfollowers = [];
    var lastSync = '';
    var whitelist = [];
    try { whitelist = JSON.parse(localStorage.getItem('whitelist') || '[]'); } catch(e) {}
    var currentRelTab = 'notBack';
    var isSyncing = false;

    var avatarColors = [
      'linear-gradient(135deg,#38bdf8,#6366f1)',
      'linear-gradient(135deg,#f43f5e,#fb923c)',
      'linear-gradient(135deg,#10b981,#14b8a6)',
      'linear-gradient(135deg,#a855f7,#ec4899)',
      'linear-gradient(135deg,#f59e0b,#ef4444)'
    ];

    var i18n = {
      fa: {
        appTitle: 'آنفالو یاب هوشمند', appSub: 'تحلیلگر امن و دقیق اینستاگرام', langBtn: 'EN',
        heroBadge: '🛡️ بدون نیاز به رمز در روش امن',
        heroTitle: 'کنترل کامل فالوورها و آنفالورها',
        welcomeText: 'با اکانت اینستاگرام خود وارد شوید یا فایل ZIP خروجی را آپلود کنید تا لیست دقیق کسانی که فالوتان نکرده‌اند را ببینید.',
        uploadLabel: '📁 آپلود فایل ZIP اینستاگرام (روش امن)',
        loginBtn: '🔐 ورود خودکار با اینستاگرام (WebView)',
        demoBtn: '▶ مشاهده با داده‌های نمونه (دمو)',
        followers: 'فالوورها', following: 'فالوینگ‌ها', notBack: 'فالوت نکردند',
        healthTitle: 'نمره سلامت پیج', healthDesc: 'بر اساس نسبت فالوور به فالوینگ و پایداری',
        growthTitle: '📈 روند فعالیت ۷ روز اخیر', growthDesc: 'نمایش الگوی تغییرات فالوورها',
        newUnfollowersTitle: '🚨 آنفالورهای جدید (نسبت به اسکن قبل)',
        tabNotBack: 'فالوت نکردند', tabFans: 'طرفداران', tabMutuals: 'متقابل', tabWhitelist: 'لیست سفید',
        exportCsv: '⬇ دانلود خروجی CSV',
        contentTitle: '⚡ تحلیل محتوا به زبان ساده',
        contentSub: 'خلاصه عملکرد ۱۲ پست و ریلز اخیر پیج شما بدون نمودارهای پیچیده',
        recentPostsTitle: '🎬 پست‌ها و ریلزهای اخیر',
        guideTitle: '📖 راهنمای دریافت فایل ZIP از اینستاگرام',
        uploadNew: 'آپلود فایل جدید / بازگشت به شروع', navDash: 'داشبورد', navRel: 'روابط', navEng: 'محتوا', navGuide: 'راهنما',
        searchPh: 'جستجوی نام کاربری...', view: 'پروفایل', openPost: 'مشاهده پست', empty: 'موردی یافت نشد.',
        noPosts: 'هنوز پستی دریافت نشده. یک بار دکمه رفرش (🔄) بالای صفحه را بزنید.',
        lastSyncPrefix: 'آخرین بروزرسانی: ',
        days: ['ش', 'ی', 'د', 'س', 'چ', 'پ', 'ج']
      },
      en: {
        appTitle: 'UnfollowTracker', appSub: 'Safe Instagram Analytics', langBtn: 'FA',
        heroBadge: '🛡️ No password needed in Safe Mode',
        heroTitle: 'Full Control of Your Followers',
        welcomeText: 'Log in with Instagram or upload your ZIP export (JSON) to see who doesn\'t follow you back.',
        uploadLabel: '📁 Upload Instagram ZIP (Safe Mode)',
        loginBtn: '🔐 Auto Login with Instagram (WebView)',
        demoBtn: '▶ Try Demo Data',
        followers: 'Followers', following: 'Following', notBack: 'Not Back',
        healthTitle: 'Page Health Score', healthDesc: 'Based on follower ratio & stability',
        growthTitle: '📈 7-Day Activity Trend', growthDesc: 'Follower activity overview',
        newUnfollowersTitle: '🚨 New Unfollowers (Since last scan)',
        tabNotBack: 'Not Back', tabFans: 'Fans', tabMutuals: 'Mutuals', tabWhitelist: 'Whitelist',
        exportCsv: '⬇ Export CSV',
        contentTitle: '⚡ Simple Content Insights',
        contentSub: 'Easy-to-read summary of your last 12 posts & reels',
        recentPostsTitle: '🎬 Recent Posts & Reels',
        guideTitle: '📖 How to download Instagram ZIP',
        uploadNew: 'Upload New File / Start Screen', navDash: 'Dashboard', navRel: 'Relations', navEng: 'Content', navGuide: 'Guide',
        searchPh: 'Search username...', view: 'Profile', openPost: 'Open Post', empty: 'No items found.',
        noPosts: 'No posts loaded yet. Tap the refresh (🔄) button at the top.',
        lastSyncPrefix: 'Last sync: ',
        days: ['Mon', 'Tue', 'Wed', 'Thu', 'Fri', 'Sat', 'Sun']
      }
    };

    function getAvatarBg(name) {
      var sum = 0;
      for (var i = 0; i < name.length; i++) sum += name.charCodeAt(i);
      return avatarColors[sum % avatarColors.length];
    }

    function toggleLang() {
      lang = lang === 'fa' ? 'en' : 'fa';
      document.documentElement.dir = lang === 'fa' ? 'rtl' : 'ltr';
      document.documentElement.lang = lang;
      var t = i18n[lang];
      document.getElementById('appTitle').innerText = t.appTitle;
      document.getElementById('appSub').innerText = t.appSub;
      document.getElementById('langBtn').innerText = t.langBtn;
      document.getElementById('heroBadge').innerText = t.heroBadge;
      document.getElementById('heroTitle').innerText = t.heroTitle;
      document.getElementById('welcomeText').innerText = t.welcomeText;
      document.getElementById('uploadLabel').innerText = t.uploadLabel;
      document.getElementById('loginBtn').innerText = t.loginBtn;
      document.getElementById('demoBtn').innerText = t.demoBtn;
      document.getElementById('searchInput').placeholder = t.searchPh;
      document.querySelectorAll('[data-i18n]').forEach(function(el) {
        var key = el.getAttribute('data-i18n');
        if (t[key]) el.innerText = t[key];
      });
      renderAll();
    }

    function extractUsernames(jsonData) {
      var users = [];
      var list = Array.isArray(jsonData) ? jsonData : (jsonData.relationships_following || jsonData.relationships_followers || []);
      list.forEach(function(item) {
        var val = '';
        if (item.string_list_data && item.string_list_data[0] && item.string_list_data[0].value) {
          val = item.string_list_data[0].value;
        } else if (item.title) {
          val = item.title;
        }
        if (val) users.push(String(val).trim().toLowerCase());
      });
      return users;
    }

    async function handleZipUpload(e) {
      var file = e.target.files[0];
      if (!file) return;
      document.getElementById('errorBox').innerText = '';
      if (typeof JSZip === 'undefined') {
        document.getElementById('statusMsg').innerText = lang === 'fa' ? 'کتابخانه ZIP بارگذاری نشد.' : 'ZIP library not loaded.';
        return;
      }
      document.getElementById('statusMsg').innerText = lang === 'fa' ? 'در حال تحلیل فایل...' : 'Analyzing ZIP...';
      try {
        var zip = await JSZip.loadAsync(file);
        var f1 = [], f2 = [];
        var names = Object.keys(zip.files);
        for (var i = 0; i < names.length; i++) {
          var name = names[i];
          var lowerName = name.toLowerCase();
          if (lowerName.indexOf('followers_') !== -1 && lowerName.endsWith('.json')) {
            f1 = f1.concat(extractUsernames(JSON.parse(await zip.files[name].async('string'))));
          }
          if (lowerName === 'following.json' || lowerName.endsWith('/following.json')) {
            f2 = f2.concat(extractUsernames(JSON.parse(await zip.files[name].async('string'))));
          }
        }
        f1 = Array.from(new Set(f1));
        f2 = Array.from(new Set(f2));
        if (!f1.length && !f2.length) {
          document.getElementById('statusMsg').innerText = lang === 'fa' ? 'فایل JSON معتبر پیدا نشد.' : 'No valid JSON found.';
          return;
        }
        processData(f1, f2, [], true);
      } catch (err) {
        document.getElementById('statusMsg').innerText = lang === 'fa' ? 'خطا در خواندن فایل ZIP.' : 'Error reading ZIP file.';
      }
    }

    function loadDemoData() {
      var demoF1 = ['ali_rezaei', 'sara.art', 'mohammad_dev', 'nima_studio', 'parisa_99', 'mina_design', 'kian_music'];
      var demoF2 = ['ali_rezaei', 'sara.art', 'celebrity_page', 'shop_tehran', 'amir_x', 'nima_studio', 'news_daily'];
      var demoPosts = [
        { code: 'demo1', likes: 420, comments: 34, views: 5400, isVideo: true, caption: 'پشت صحنه ساخت انیمیشن جدید با هوش مصنوعی...', takenAt: Math.floor(Date.now()/1000) - 86400 },
        { code: 'demo2', likes: 185, comments: 12, views: 0, isVideo: false, caption: 'معرفی ابزارهای کاربردی این هفته برای تولید محتوا', takenAt: Math.floor(Date.now()/1000) - 259200 },
        { code: 'demo3', likes: 95, comments: 5, views: 1100, isVideo: true, caption: 'تست نورپردازی جدید استودیو', takenAt: Math.floor(Date.now()/1000) - 518400 }
      ];
      processData(demoF1, demoF2, demoPosts, false);
      newUnfollowers = ['old_friend_1', 'ex_colleague'];
      renderAll();
    }

    function processData(newF1, newF2, newPosts, saveToStorage) {
      var cleanF1 = Array.from(new Set((newF1 || []).map(function(u) { return String(u).trim().toLowerCase(); })));
      var cleanF2 = Array.from(new Set((newF2 || []).map(function(u) { return String(u).trim().toLowerCase(); })));
      var cleanPosts = Array.isArray(newPosts) ? newPosts : [];

      if (saveToStorage) {
        var prev = [];
        try { prev = JSON.parse(localStorage.getItem('last_followers') || '[]'); } catch(e) {}
        if (prev.length) {
          newUnfollowers = prev.filter(function(u) { return cleanF1.indexOf(u) === -1; });
        }
        lastSync = new Date().toLocaleString('fa-IR', { hour: '2-digit', minute: '2-digit', month: 'short', day: 'numeric' });
        try {
          localStorage.setItem('last_followers', JSON.stringify(cleanF1));
          localStorage.setItem('last_following', JSON.stringify(cleanF2));
          localStorage.setItem('last_posts', JSON.stringify(cleanPosts));
          localStorage.setItem('last_unfollowers', JSON.stringify(newUnfollowers));
          localStorage.setItem('last_sync', lastSync);
        } catch(e) {}
      }

      followers = cleanF1;
      following = cleanF2;
      posts = cleanPosts;
      document.getElementById('onboardingView').classList.add('hidden');
      document.getElementById('mainApp').classList.remove('hidden');
      document.getElementById('bottomNav').classList.remove('hidden');
      document.getElementById('refreshBtn').classList.remove('hidden');
      renderAll();
    }

    function loadSavedScan() {
      try {
        var savedF1 = JSON.parse(localStorage.getItem('last_followers') || '[]');
        var savedF2 = JSON.parse(localStorage.getItem('last_following') || '[]');
        var savedPosts = JSON.parse(localStorage.getItem('last_posts') || '[]');
        if (savedF1.length || savedF2.length) {
          newUnfollowers = JSON.parse(localStorage.getItem('last_unfollowers') || '[]');
          lastSync = localStorage.getItem('last_sync') || '';
          processData(savedF1, savedF2, savedPosts, false);
        }
      } catch(e) {}

      if (window.Capacitor && window.Capacitor.Plugins && window.Capacitor.Plugins.InstagramLogin && window.Capacitor.Plugins.InstagramLogin.addListener) {
        window.Capacitor.Plugins.InstagramLogin.addListener('syncProgress', function(data) {
          if (data && data.message) {
            document.getElementById('syncBannerText').innerText = data.message;
          }
        });
      }
    }

    function toggleWhitelist(u) {
      if (whitelist.indexOf(u) !== -1) whitelist = whitelist.filter(function(x) { return x !== u; });
      else whitelist.push(u);
      try { localStorage.setItem('whitelist', JSON.stringify(whitelist)); } catch(e) {}
      renderAll();
    }

    function getListByTab(tab) {
      if (tab === 'notBack') return following.filter(function(u) { return followers.indexOf(u) === -1 && whitelist.indexOf(u) === -1; });
      if (tab === 'fans') return followers.filter(function(u) { return following.indexOf(u) === -1; });
      if (tab === 'mutuals') return followers.filter(function(u) { return following.indexOf(u) !== -1; });
      if (tab === 'whitelist') return whitelist;
      return [];
    }

    function userCardHTML(u, subText, showWhitelist) {
      var letter = u.charAt(0) || '?';
      var bg = getAvatarBg(u);
      var wlBtn = showWhitelist
        ? '<button class="mini-btn" onclick="toggleWhitelist(\'' + u + '\')">' + (whitelist.indexOf(u) !== -1 ? '🛡️' : '➕') + '</button>'
        : '';
      var badge = subText ? '<span class="badge">' + subText + '</span>' : '';
      return '<div class="user-item">' +
        '<div class="user-left">' +
          '<div class="avatar" style="background:' + bg + '">' + letter + '</div>' +
          '<div class="user-info"><span class="username">@' + u + '</span>' + badge + '</div>' +
        '</div>' +
        '<div class="actions">' + wlBtn + '<a class="mini-btn" href="https://instagram.com/' + u + '" target="_blank">' + i18n[lang].view + '</a></div>' +
      '</div>';
    }

    function renderContentAnalysis() {
      var sumEl = document.getElementById('contentSummary');
      var listEl = document.getElementById('postsList');

      if (!posts || !posts.length) {
        sumEl.innerHTML = '<div class="summary-verdict">' + i18n[lang].noPosts + '</div>';
        listEl.innerHTML = '';
        return;
      }

      var totalEng = 0;
      var totalViews = 0;
      var videoCount = 0;
      var bestPost = posts[0];

      posts.forEach(function(p) {
        var eng = (p.likes || 0) + (p.comments || 0);
        totalEng += eng;
        if (p.views > 0) { totalViews += p.views; videoCount++; }
        if (eng > ((bestPost.likes || 0) + (bestPost.comments || 0))) bestPost = p;
      });

      var avgEng = Math.max(1, Math.round(totalEng / posts.length));
      var engRate = followers.length > 0 ? ((avgEng / followers.length) * 100) : 0;
      var engRateStr = engRate.toFixed(1) + '%';
      var avgViews = videoCount > 0 ? Math.round(totalViews / videoCount) : 0;

      var bestHourText = '';
      if (bestPost && bestPost.takenAt) {
        var d = new Date(bestPost.takenAt * 1000);
        var h = d.getHours();
        bestHourText = lang === 'fa' ? ('حدود ساعت ' + h + ':00') : ('Around ' + h + ':00');
      }

      var verdict = '';
      if (lang === 'fa') {
        if (engRate >= 5) {
          verdict = '🔥 عملکرد پیجت خیلی خوبه! به‌طور میانگین هر پستت حدود ' + avgEng + ' تعامل (لایک و کامنت) می‌گیره. بهترین محتوات ' + (bestHourText ? bestHourText + ' منتشر شده.' : 'خیلی خوب دیده شده.');
        } else if (engRate >= 2) {
          verdict = '✨ وضعیت تعامل پیجت نرمال و خوبه (میانگین ' + avgEng + ' تعامل در هر پست). با انتشار بیشتر در ساعت‌هایی مثل ' + (bestHourText || 'عصر و شب') + ' می‌تونی رشد بهتری بگیری.';
        } else {
          verdict = '💡 میانگین تعامل هر پستت الان حدود ' + avgEng + ' نفره. ریلزهای کوتاه‌تر با شروع جذاب‌تر می‌تونن بازدید و تعاملت رو بالاتر ببرن.';
        }
      } else {
        if (engRate >= 5) {
          verdict = '🔥 Strong performance! Your posts average ' + avgEng + ' likes & comments. Your top post performed best ' + (bestHourText ? bestHourText + '.' : 'recently.');
        } else if (engRate >= 2) {
          verdict = '✨ Healthy engagement (avg ' + avgEng + ' per post). Posting more often ' + (bestHourText || 'in peak hours') + ' can boost reach.';
        } else {
          verdict = '💡 Your posts average ' + avgEng + ' interactions. Shorter reels with a strong first 3 seconds can help increase engagement.';
        }
      }

      sumEl.innerHTML =
        '<div class="stats-grid-2">' +
          '<div class="stat-box"><span>' + (lang === 'fa' ? 'میانگین تعامل هر پست' : 'Avg Engagement') + '</span><strong class="accent-text">' + avgEng + '</strong></div>' +
          '<div class="stat-box"><span>' + (lang === 'fa' ? 'نرخ تعامل پیج' : 'Engagement Rate') + '</span><strong class="success-text">' + engRateStr + '</strong></div>' +
        '</div>' +
        (avgViews > 0 ? '<div style="font-size:0.78rem;color:var(--muted);text-align:center;margin-bottom:6px;">' + (lang === 'fa' ? 'میانگین بازدید ریلزها: ' : 'Avg Reel Views: ') + '<b style="color:var(--text)">' + avgViews.toLocaleString() + '</b></div>' : '') +
        '<div class="summary-verdict">' + verdict + '</div>';

      listEl.innerHTML = posts.map(function(p) {
        var eng = (p.likes || 0) + (p.comments || 0);
        var ratio = eng / avgEng;
        var pillClass = 'mid';
        var insight = '';

        if (ratio >= 1.35) {
          pillClass = '';
          insight = lang === 'fa'
            ? ('🔥 عملکرد عالی! ' + ratio.toFixed(1) + ' برابر میانگین پیجت تعامل گرفته.')
            : ('🔥 Great! ' + ratio.toFixed(1) + 'x higher engagement than your average.');
        } else if (ratio >= 0.8) {
          pillClass = 'mid';
          insight = lang === 'fa'
            ? '✨ عملکرد متعادل و هم‌سطح میانگین پیج.'
            : '✨ Solid performance, right around your average.';
        } else {
          pillClass = 'low';
          insight = lang === 'fa'
            ? '📉 تعامل این پست کمتر از میانگین پیجت بوده.'
            : '📉 Below your average engagement.';
        }

        var typeLabel = p.isVideo
          ? (lang === 'fa' ? '🎬 ریلز / ویدیو' : '🎬 Reel / Video')
          : (lang === 'fa' ? '📷 پست' : '📷 Post');
        var capText = p.caption ? p.caption : (lang === 'fa' ? '(بدون کپشن)' : '(No caption)');
        var linkHtml = p.code ? '<a class="mini-btn" href="https://instagram.com/p/' + p.code + '/" target="_blank">' + i18n[lang].openPost + '</a>' : '';

        return '<div class="post-card">' +
          '<div class="post-top"><span class="post-type">' + typeLabel + '</span>' + linkHtml + '</div>' +
          '<p class="post-cap">' + capText + '</p>' +
          '<div class="post-metrics">' +
            '<span>❤️ <b>' + (p.likes || 0).toLocaleString() + '</b></span>' +
            '<span>💬 <b>' + (p.comments || 0).toLocaleString() + '</b></span>' +
            (p.views > 0 ? '<span>👁️ <b>' + p.views.toLocaleString() + '</b></span>' : '') +
          '</div>' +
          '<div class="insight-pill ' + pillClass + '">' + insight + '</div>' +
        '</div>';
      }).join('');
    }

    function renderAll() {
      var syncEl = document.getElementById('lastSyncText');
      syncEl.innerText = lastSync ? (i18n[lang].lastSyncPrefix + lastSync) : '';

      var notBack = getListByTab('notBack');
      document.getElementById('statFollowers').innerText = followers.length;
      document.getElementById('statFollowing').innerText = following.length;
      document.getElementById('statNotBack').innerText = notBack.length;

      var score = Math.min(99, Math.max(40, Math.round((followers.length / Math.max(1, following.length)) * 75)));
      document.getElementById('healthScore').innerText = score;
      var ring = document.getElementById('healthRing');
      if (ring) {
        var circ = 207.3;
        ring.style.strokeDashoffset = circ - (circ * score / 100);
        ring.style.stroke = score >= 75 ? '#10b981' : (score >= 55 ? '#f59e0b' : '#f43f5e');
      }

      var heights = [45, 58, 52, 70, 66, 82, Math.min(100, Math.max(35, score))];
      var days = i18n[lang].days;
      document.getElementById('growthChart').innerHTML = heights.map(function(h, idx) {
        return '<div class="bar-col' + (idx === 6 ? ' today' : '') + '">' +
          '<div class="bar-fill" style="height:' + h + '%"></div>' +
          '<span class="bar-label">' + days[idx] + '</span>' +
        '</div>';
      }).join('');

      var dashUnf = document.getElementById('dashNewUnfollowers');
      dashUnf.innerHTML = newUnfollowers.length
        ? newUnfollowers.map(function(u) { return userCardHTML(u, lang === 'fa' ? 'آنفالو جدید' : 'New unfollower', false); }).join('')
        : '<p style="color:var(--muted);font-size:0.8rem;text-align:center;">' + i18n[lang].empty + '</p>';

      renderRelList();
      renderContentAnalysis();
    }

    function setRelTab(tab, btn) {
      currentRelTab = tab;
      document.querySelectorAll('.tab-btn').forEach(function(b) { b.classList.remove('active'); });
      btn.classList.add('active');
      renderRelList();
    }

    function renderRelList() {
      var q = document.getElementById('searchInput').value.toLowerCase();
      var list = getListByTab(currentRelTab).filter(function(u) { return u.toLowerCase().indexOf(q) !== -1; });
      var el = document.getElementById('relList');
      if (!list.length) {
        el.innerHTML = '<p style="text-align:center;color:var(--muted);font-size:0.85rem;padding:18px 0;">' + i18n[lang].empty + '</p>';
        return;
      }
      el.innerHTML = list.map(function(u) { return userCardHTML(u, '', true); }).join('');
    }

    function exportCSV() {
      var list = getListByTab(currentRelTab);
      var csv = 'username,url\n' + list.map(function(u) { return u + ',https://instagram.com/' + u; }).join('\n');
      var blob = new Blob([csv], { type: 'text/csv' });
      var a = document.createElement('a');
      a.href = URL.createObjectURL(blob);
      a.download = 'unfollow-' + currentRelTab + '.csv';
      a.click();
    }

    function switchNav(sec, btn) {
      ['dashboard', 'relations', 'engagement', 'guide'].forEach(function(s) {
        document.getElementById('sec-' + s).classList.toggle('hidden', s !== sec);
      });
      document.querySelectorAll('.nav-item').forEach(function(b) { b.classList.remove('active'); });
      btn.classList.add('active');
    }

    function resetApp() {
      document.getElementById('mainApp').classList.add('hidden');
      document.getElementById('bottomNav').classList.add('hidden');
      document.getElementById('refreshBtn').classList.add('hidden');
      document.getElementById('syncBanner').classList.add('hidden');
      document.getElementById('onboardingView').classList.remove('hidden');
      document.getElementById('statusMsg').innerText = '';
    }

    async function refreshData() {
      if (isSyncing) return;
      if (!window.Capacitor || !window.Capacitor.Plugins || !window.Capacitor.Plugins.InstagramLogin) {
        return;
      }
      isSyncing = true;
      var btn = document.getElementById('refreshBtn');
      var banner = document.getElementById('syncBanner');
      var bannerText = document.getElementById('syncBannerText');

      btn.classList.add('spinning');
      banner.classList.remove('hidden');
      bannerText.innerText = lang === 'fa' ? 'در حال همگام‌سازی در پس‌زمینه...' : 'Syncing in background...';

      try {
        var result = await window.Capacitor.Plugins.InstagramLogin.silentSync();
        var f1 = result && result.followers ? result.followers : [];
        var f2 = result && result.following ? result.following : [];
        var pList = result && result.posts ? result.posts : [];
        if (f1.length || f2.length) {
          processData(f1, f2, pList, true);
          bannerText.innerText = lang === 'fa' ? '✅ اطلاعات و تحلیل محتوا بروزرسانی شد.' : '✅ Updated successfully.';
          setTimeout(function() { banner.classList.add('hidden'); }, 2500);
        } else {
          banner.classList.add('hidden');
        }
      } catch (err) {
        var msg = err && err.message ? err.message : String(err);
        if (msg.indexOf('NEED_LOGIN') !== -1) {
          banner.classList.add('hidden');
          isSyncing = false;
          btn.classList.remove('spinning');
          startInstagramLogin();
          return;
        }
        bannerText.innerText = lang === 'fa' ? ('خطا در بروزرسانی: ' + msg) : ('Sync error: ' + msg);
        setTimeout(function() { banner.classList.add('hidden'); }, 4500);
      } finally {
        isSyncing = false;
        btn.classList.remove('spinning');
      }
    }

    async function startInstagramLogin() {
      document.getElementById('errorBox').innerText = '';
      if (!window.Capacitor || !window.Capacitor.Plugins || !window.Capacitor.Plugins.InstagramLogin) {
        document.getElementById('statusMsg').innerText = lang === 'fa'
          ? 'پلاگین لاگین شناسایی نشد (فقط داخل اپ اندروید کار می‌کند).'
          : 'Login plugin not found.';
        return;
      }
      try {
        document.getElementById('statusMsg').innerText = lang === 'fa' ? 'در حال باز کردن اینستاگرام...' : 'Opening Instagram...';
        var result = await window.Capacitor.Plugins.InstagramLogin.openLogin();
        var f1 = result && result.followers ? result.followers : [];
        var f2 = result && result.following ? result.following : [];
        var pList = result && result.posts ? result.posts : [];
        if (!f1.length && !f2.length) {
          throw new Error(lang === 'fa' ? 'لیستی دریافت نشد.' : 'No lists received.');
        }
        processData(f1, f2, pList, true);
      } catch (err) {
        document.getElementById('statusMsg').innerText = lang === 'fa' ? 'ورود لغو شد یا خطایی رخ داد.' : 'Login cancelled or failed.';
        document.getElementById('errorBox').innerText = err && err.message ? err.message : String(err);
      }
    }

    window.addEventListener('DOMContentLoaded', loadSavedScan);
  </script>
</body>
</html>
