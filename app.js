(() => {
  'use strict';

  const STORAGE_KEY = 'neracaku_pwa_state_v1';
  const MONTHS_ID = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des'];
  const MONTHS_FULL_ID = [
    'Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni',
    'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'
  ];

  const EXPENSE_CATEGORIES = ['Makan & Minum', 'Transportasi', 'Tagihan & Utilitas', 'Belanja', 'Kesehatan', 'Hiburan', 'Cicilan', 'Lainnya'];
  const INCOME_CATEGORIES = ['Gaji', 'Bonus', 'Freelance', 'Investasi', 'Hadiah', 'Lainnya'];

  // Icons
  const SVG = {
    downLeft: '<svg viewBox="0 0 24 24" class="icon"><path d="M17 7 7 17M17 17H7V7"/></svg>',
    upRight: '<svg viewBox="0 0 24 24" class="icon"><path d="M7 17 17 7M7 7h10v10"/></svg>',
    swap: '<svg viewBox="0 0 24 24" class="icon"><path d="M16 3l4 4-4 4M20 7H4M8 21l-4-4 4-4M4 17h16"/></svg>',
    trash: '<svg viewBox="0 0 24 24" class="icon" style="width:18px;height:18px"><path d="M3 6h18M8 6V4h8v2M6 6l1 14h10l1-14"/></svg>',
    calendar: '<svg viewBox="0 0 24 24" class="icon" style="width:18px;height:18px"><rect x="3" y="4" width="18" height="18" rx="2"/><path d="M16 2v4M8 2v4M3 10h18"/></svg>',
    chevronLeft: '<svg viewBox="0 0 24 24" class="icon"><path d="M15 18l-6-6 6-6"/></svg>',
    chevronRight: '<svg viewBox="0 0 24 24" class="icon"><path d="M9 18l6-6-6-6"/></svg>',
    plus: '<svg viewBox="0 0 24 24" class="icon" style="width:18px;height:18px"><path d="M12 5v14M5 12h14"/></svg>',
    wallet: '<svg viewBox="0 0 24 24" class="icon"><path d="M21 12V7a2 2 0 0 0-2-2H5a2 2 0 0 0-2 2v10a2 2 0 0 0 2 2h14a2 2 0 0 0 2-2v-3"/><path d="M16 12h5"/></svg>',
    trend: '<svg viewBox="0 0 24 24" class="icon"><path d="M3 17l6-6 4 4 8-8"/><path d="M14 7h7v7"/></svg>',
    scale: '<svg viewBox="0 0 24 24" class="icon"><path d="M4 19h16M6 16V8M12 16V5M18 16v-6"/></svg>',
    ratio: '<svg viewBox="0 0 24 24" class="icon"><path d="M12 20V10M18 20V4M6 20v-4"/></svg>',
    settings: '<svg viewBox="0 0 24 24" class="icon"><circle cx="12" cy="12" r="3"/><path d="M12 2v3M12 19v3M4.93 4.93l2.12 2.12M16.95 16.95l2.12 2.12M2 12h3M19 12h3M4.93 19.07l2.12-2.12M16.95 7.05l2.12-2.12"/></svg>'
  };

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function jakartaTodayIso() {
    const fmt = new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Asia/Jakarta',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    });
    return fmt.format(new Date());
  }

  function currentMonthKey() {
    return jakartaTodayIso().slice(0, 7);
  }

  function shiftMonth(ym, delta) {
    const [y, m] = ym.split('-').map(Number);
    const d = new Date(Date.UTC(y, m - 1 + delta, 1));
    return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, '0')}`;
  }

  function formatMonthFull(ym) {
    const [y, m] = ym.split('-').map(Number);
    return `${MONTHS_FULL_ID[(m || 1) - 1]} ${y}`;
  }

  function formatMonthShort(ym) {
    const m = Number(ym.split('-')[1] || 1);
    return MONTHS_ID[m - 1];
  }

  function formatDateId(iso) {
    const [y, m, d] = iso.split('-').map(Number);
    const dt = new Date(Date.UTC(y, m - 1, d));
    return new Intl.DateTimeFormat('id-ID', {
      weekday: 'long',
      day: 'numeric',
      month: 'long',
      year: 'numeric',
      timeZone: 'UTC'
    }).format(dt);
  }

  function formatRp(val) {
    const n = Math.round(Number(val) || 0);
    const sign = n < 0 ? '-' : '';
    const abs = Math.abs(n).toLocaleString('id-ID');
    return `${sign}Rp${abs}`;
  }

  function formatRpCompact(val) {
    const n = Math.round(Number(val) || 0);
    const sign = n < 0 ? '-' : '';
    const abs = Math.abs(n);
    if (abs >= 1_000_000_000) return `${sign}Rp${(abs / 1_000_000_000).toLocaleString('id-ID', { maximumFractionDigits: 1 })} M`;
    if (abs >= 1_000_000) return `${sign}Rp${(abs / 1_000_000).toLocaleString('id-ID', { maximumFractionDigits: 1 })} jt`;
    if (abs >= 1_000) return `${sign}Rp${(abs / 1_000).toLocaleString('id-ID', { maximumFractionDigits: 0 })} rb`;
    return `${sign}Rp${abs}`;
  }

  function formatPct(num) {
    if (!Number.isFinite(num)) return 'N/A';
    return `${num.toLocaleString('id-ID', { minimumFractionDigits: 1, maximumFractionDigits: 1 })}%`;
  }

  function parseAmountId(raw) {
    let s = String(raw || '').trim().toLowerCase().replace(/rp/g, '').replace(/\s+/g, '');
    if (!s) return 0;
    let mult = 1;
    if (s.endsWith('jt') || s.endsWith('juta')) {
      mult = 1_000_000;
      s = s.replace(/(jt|juta)$/, '');
    } else if (s.endsWith('rb') || s.endsWith('ribu') || s.endsWith('k')) {
      mult = 1_000;
      s = s.replace(/(rb|ribu|k)$/, '');
    } else if (s.endsWith('m') || s.endsWith('miliar')) {
      mult = 1_000_000_000;
      s = s.replace(/(m|miliar)$/, '');
    }
    if (mult > 1) {
      s = s.replace(/\./g, '').replace(',', '.');
      const v = parseFloat(s);
      return Number.isFinite(v) && v > 0 ? Math.round(v * mult) : 0;
    }
    const digits = s.replace(/[^0-9]/g, '');
    return digits ? parseInt(digits, 10) : 0;
  }

  function uid(prefix = 'id') {
    return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
  }

  function buildDemoState() {
    const cm = currentMonthKey();
    const today = jakartaTodayIso();
    const dayOfMonth = Number(today.slice(8, 10));
    const clampDay = (ym, d) => {
      const [y, m] = ym.split('-').map(Number);
      const maxD = new Date(Date.UTC(y, m, 0)).getUTCDate();
      return `${ym}-${String(Math.min(d, maxD)).padStart(2, '0')}`;
    };

    const accounts = [
      { id: 'acc_bca', name: 'Bank BCA', kind: 'KAS', openingBalance: 14_500_000 },
      { id: 'acc_jago', name: 'Kantong Jago', kind: 'KAS', openingBalance: 9_200_000 },
      { id: 'acc_gopay', name: 'GoPay', kind: 'KAS', openingBalance: 850_000 },
      { id: 'acc_rdn', name: 'Bibit Reksa Dana', kind: 'INVESTASI', openingBalance: 38_000_000 },
      { id: 'acc_emas', name: 'Tabungan Emas', kind: 'INVESTASI', openingBalance: 15_400_000 }
    ];

    const debts = [
      { id: 'debt_cc', name: 'Kartu Kredit', balance: 2_350_000, monthlyDue: 1_200_000 },
      { id: 'debt_motor', name: 'Cicilan Motor', balance: 11_400_000, monthlyDue: 950_000 }
    ];

    const goals = [
      { id: 'goal_darurat', name: 'Dana Darurat 6 Bulan', target: 45_000_000, saved: 28_500_000 },
      { id: 'goal_liburan', name: 'Liburan Akhir Tahun', target: 12_000_000, saved: 7_400_000 },
      { id: 'goal_rumah', name: 'DP Rumah Pertama', target: 120_000_000, saved: 42_000_000 }
    ];

    const txs = [];
    for (let i = 5; i >= 0; i--) {
      const ym = shiftMonth(cm, -i);
      const isCurr = i === 0;
      const gDay = isCurr ? Math.min(1, dayOfMonth) : 1;
      txs.push({
        id: uid('tx'),
        date: clampDay(ym, gDay),
        type: 'INCOME',
        amount: 12_500_000,
        category: 'Gaji',
        note: `Gaji Bulanan ${formatMonthShort(ym)}`,
        accountId: 'acc_bca',
        toAccountId: null
      });
      if (i % 2 === 0 && (!isCurr || dayOfMonth >= 12)) {
        txs.push({
          id: uid('tx'),
          date: clampDay(ym, 12),
          type: 'INCOME',
          amount: 2_200_000 + i * 150_000,
          category: 'Freelance',
          note: 'Proyek Desain & Konsultasi',
          accountId: 'acc_jago',
          toAccountId: null
        });
      }
      const monthlyItems = [
        { day: 3, amt: 1_850_000, cat: 'Tagihan & Utilitas', note: 'Listrik, Air & Internet', acc: 'acc_bca' },
        { day: 5, amt: 950_000, cat: 'Cicilan', note: 'Cicilan Motor Bulanan', acc: 'acc_bca' },
        { day: 7, amt: 620_000 + i * 40_000, cat: 'Makan & Minum', note: 'Belanja Dapur & Kopi', acc: 'acc_gopay' },
        { day: 10, amt: 450_000, cat: 'Transportasi', note: 'BBM & Commuter Line', acc: 'acc_gopay' },
        { day: 15, amt: 1_150_000, cat: 'Belanja', note: 'Kebutuhan Rumah Tangga', acc: 'acc_jago' },
        { day: 18, amt: 380_000, cat: 'Hiburan', note: 'Langganan & Bioskop', acc: 'acc_gopay' },
        { day: 22, amt: 520_000, cat: 'Kesehatan', note: 'Apotek & Vitamin', acc: 'acc_bca' }
      ];
      for (const item of monthlyItems) {
        if (!isCurr || item.day <= dayOfMonth) {
          txs.push({
            id: uid('tx'),
            date: clampDay(ym, item.day),
            type: 'EXPENSE',
            amount: item.amt,
            category: item.cat,
            note: item.note,
            accountId: item.acc,
            toAccountId: null
          });
        }
      }
      if (!isCurr || dayOfMonth >= 2) {
        txs.push({
          id: uid('tx'),
          date: clampDay(ym, 2),
          type: 'TRANSFER',
          amount: 2_500_000,
          category: 'Transfer',
          note: 'Autodebit Investasi Reksa Dana',
          accountId: 'acc_bca',
          toAccountId: 'acc_rdn'
        });
      }
    }

    return {
      isDemo: true,
      accounts,
      debts,
      goals,
      transactions: txs.sort((a, b) => b.date.localeCompare(a.date))
    };
  }

  function buildEmptyState() {
    return {
      isDemo: false,
      accounts: [
        { id: 'acc_cash', name: 'Kas / Dompet', kind: 'KAS', openingBalance: 0 },
        { id: 'acc_bank', name: 'Rekening Bank Utama', kind: 'KAS', openingBalance: 0 }
      ],
      debts: [],
      goals: [],
      transactions: []
    };
  }

  // App state (declared before loadState/saveState to avoid TDZ ReferenceError on first visit)
  let state = null;

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && Array.isArray(parsed.accounts) && Array.isArray(parsed.transactions)) {
          return parsed;
        }
      }
    } catch (_) {}
    const demo = buildDemoState();
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(demo));
    } catch (_) {}
    return demo;
  }

  function saveState(next) {
    state = next;
    try {
      localStorage.setItem(STORAGE_KEY, JSON.stringify(state));
    } catch (_) {}
    updateSyncLabel();
  }

  state = loadState();
  let currentView = 'analytics';
  let selectedMonth = currentMonthKey();
  let selectedChartMonth = currentMonthKey();
  let txFilterType = 'ALL';
  let txSearch = '';
  let deferredInstallPrompt = null;
  let cloudStatus = {
    signedIn: false,
    email: '',
    online: typeof navigator !== 'undefined' ? navigator.onLine : true,
    syncing: false,
    pendingCount: 0,
    lastSyncTime: null,
    lastError: null
  };

  function queueCloud(op) {
    if (window.NeracaKuCloud && typeof window.NeracaKuCloud.enqueue === 'function') {
      window.NeracaKuCloud.enqueue(op);
    }
  }

  const VIEW_TITLES = {
    analytics: 'Analitik',
    transactions: 'Transaksi',
    savings: 'Tabungan & Aset',
    cashflow: 'Arus Kas',
    balance: 'Neraca',
    ratios: 'Rasio Sehat',
    settings: 'Setelan'
  };

  // Calculations
  function computeAccountBalance(acc) {
    let bal = Math.round(acc.openingBalance || 0);
    for (const tx of state.transactions) {
      if (tx.type === 'INCOME' && tx.accountId === acc.id) bal += tx.amount;
      else if (tx.type === 'EXPENSE' && tx.accountId === acc.id) bal -= tx.amount;
      else if (tx.type === 'TRANSFER') {
        if (tx.accountId === acc.id) bal -= tx.amount;
        if (tx.toAccountId === acc.id) bal += tx.amount;
      }
    }
    return bal;
  }

  function getSummaryForMonth(ym) {
    let income = 0;
    let expense = 0;
    const byCat = {};
    const txs = state.transactions.filter((t) => t.date.startsWith(ym));
    for (const t of txs) {
      if (t.type === 'INCOME') income += t.amount;
      else if (t.type === 'EXPENSE') {
        expense += t.amount;
        byCat[t.category] = (byCat[t.category] || 0) + t.amount;
      }
    }
    const surplus = income - expense;
    const savingsRate = income > 0 ? (surplus / income) * 100 : NaN;
    return { income, expense, surplus, savingsRate, byCat, txs };
  }

  function getNetWorthData() {
    let cash = 0;
    let investment = 0;
    const accountRows = state.accounts.map((a) => {
      const bal = computeAccountBalance(a);
      if (a.kind === 'INVESTASI') investment += bal;
      else cash += bal;
      return { ...a, balance: bal };
    });
    const totalAssets = cash + investment;
    const totalDebts = state.debts.reduce((s, d) => s + Math.round(d.balance || 0), 0);
    const netWorth = totalAssets - totalDebts;
    return { cash, investment, totalAssets, totalDebts, netWorth, accountRows };
  }

  function getLatestTxMonth() {
    if (!state.transactions.length) return null;
    const sorted = [...state.transactions].sort((a, b) => b.date.localeCompare(a.date));
    return sorted[0].date.slice(0, 7);
  }

  // Toast
  let toastTimer = null;
  function showToast(msg) {
    const el = document.getElementById('toast');
    el.textContent = msg;
    el.classList.remove('hidden');
    clearTimeout(toastTimer);
    toastTimer = setTimeout(() => el.classList.add('hidden'), 2600);
  }

  function updateSyncLabel() {
    const online = typeof navigator !== 'undefined' ? navigator.onLine : true;
    const pending = cloudStatus.pendingCount || 0;
    let label = online ? 'Lokal • Tersimpan' : 'Lokal • Offline';
    if (cloudStatus.signedIn) {
      if (cloudStatus.syncing) label = 'Menyinkronkan...';
      else if (!online) label = pending > 0 ? `Offline • ${pending} tertunda` : 'Offline • Tersimpan';
      else if (pending > 0) label = `${pending} tertunda • Online`;
      else if (cloudStatus.lastSyncTime) label = `Tersinkron ${cloudStatus.lastSyncTime}`;
      else label = 'Cloud • Terhubung';
    } else if (!online) {
      label = pending > 0 ? `Offline • ${pending} tertunda` : 'Lokal • Offline';
    }
    const el1 = document.getElementById('syncStatus');
    const el2 = document.getElementById('sidebarSyncStatus');
    if (el1) el1.textContent = label;
    if (el2) el2.textContent = label;
  }

  // Natural Language Quick Parser
  function parseNaturalInput(text) {
    const clean = String(text || '').trim();
    if (!clean) return null;
    const amountMatch = clean.match(/(?:rp\s*)?(\d+(?:[.,]\d+)?\s*(?:juta|jt|ribu|rb|k|miliar|m)?)\b/i);
    if (!amountMatch) return null;
    const amount = parseAmountId(amountMatch[1]);
    if (amount <= 0) return null;
    const lower = clean.toLowerCase();
    let type = 'EXPENSE';
    let category = 'Lainnya';
    if (/(gaji|bonus|freelance|dapat|terima|pendapatan|hadiah|dividen|pemasukan)/.test(lower)) {
      type = 'INCOME';
      if (/gaji/.test(lower)) category = 'Gaji';
      else if (/bonus/.test(lower)) category = 'Bonus';
      else if (/freelance|proyek/.test(lower)) category = 'Freelance';
      else if (/dividen|invest/.test(lower)) category = 'Investasi';
      else category = 'Lainnya';
    } else {
      if (/(makan|kopi|minum|bakso|nasi|sarapan|jajan|snack|resto|kafe)/.test(lower)) category = 'Makan & Minum';
      else if (/(bensin|bbm|gojek|grab|tol|parkir|kereta|mrt|ojol|transport)/.test(lower)) category = 'Transportasi';
      else if (/(listrik|pln|air|pdam|wifi|internet|pulsa|paket|tagihan)/.test(lower)) category = 'Tagihan & Utilitas';
      else if (/(belanja|indomaret|alfamart|supermarket|tokped|shopee|baju)/.test(lower)) category = 'Belanja';
      else if (/(obat|dokter|klinik|rs|apotek|vitamin|sehat)/.test(lower)) category = 'Kesehatan';
      else if (/(nonton|bioskop|game|netflix|spotify|hiburan)/.test(lower)) category = 'Hiburan';
      else if (/(cicil|kredit|kpr|angsuran)/.test(lower)) category = 'Cicilan';
    }
    const note = clean.replace(amountMatch[0], '').replace(/\s{2,}/g, ' ').trim() || category;
    return { type, amount, category, note };
  }

  // Modal helpers
  function openModal(html, onBind) {
    const backdrop = document.getElementById('modalBackdrop');
    const sheet = document.getElementById('modalSheet');
    sheet.innerHTML = html;
    backdrop.classList.remove('hidden');
    if (onBind) onBind(sheet);
  }

  function closeModal() {
    document.getElementById('modalBackdrop').classList.add('hidden');
    document.getElementById('modalSheet').innerHTML = '';
  }

  // Shared Month Selector Bar
  function renderMonthBar() {
    return `
      <div class="month-bar">
        <button class="icon-btn" data-month-shift="-1" aria-label="Bulan sebelumnya" type="button">${SVG.chevronLeft}</button>
        <button class="month-pill" data-action="open-month-picker" type="button">${SVG.calendar}<span>${esc(formatMonthFull(selectedMonth))}</span></button>
        <button class="icon-btn" data-month-shift="1" aria-label="Bulan berikutnya" type="button">${SVG.chevronRight}</button>
      </div>
    `;
  }

  // Views
  function renderAnalytics() {
    const nw = getNetWorthData();
    const sm = getSummaryForMonth(selectedMonth);
    const months = [];
    for (let i = 5; i >= 0; i--) {
      const ym = shiftMonth(selectedMonth, -i);
      const s = getSummaryForMonth(ym);
      months.push({ ym, label: formatMonthShort(ym), income: s.income, expense: s.expense });
    }
    const maxBar = Math.max(1_000_000, ...months.flatMap((m) => [m.income, m.expense]));
    if (!months.some((m) => m.ym === selectedChartMonth)) selectedChartMonth = selectedMonth;
    const activeBar = months.find((m) => m.ym === selectedChartMonth) || months[months.length - 1];

    const latestYm = getLatestTxMonth();
    const emptyMonthBanner = sm.txs.length === 0 && latestYm && latestYm !== selectedMonth
      ? `<div class="banner-warn">
          <span>Belum ada transaksi di <strong>${esc(formatMonthFull(selectedMonth))}</strong>.</span>
          <button class="btn btn-lime btn-sm" data-jump-month="${esc(latestYm)}" type="button">Loncat ke ${esc(formatMonthFull(latestYm))}</button>
        </div>` : '';

    const catEntries = Object.entries(sm.byCat).sort((a, b) => b[1] - a[1]);
    const catHtml = catEntries.length
      ? catEntries.map(([cat, amt]) => {
          const pct = sm.expense > 0 ? (amt / sm.expense) * 100 : 0;
          return `
            <div>
              <div class="row-between">
                <strong style="font-size:0.9rem">${esc(cat)}</strong>
                <span class="tabular" style="font-size:0.88rem">${formatRp(amt)} <span class="muted">(${formatPct(pct)})</span></span>
              </div>
              <div class="progress-track"><div class="progress-fill lavender" style="width:${Math.min(100, pct).toFixed(1)}%"></div></div>
            </div>
          `;
        }).join('')
      : `<div class="muted">Belum ada pengeluaran pada bulan ini.</div>`;

    const statusBadge = !Number.isFinite(sm.savingsRate)
      ? '<span class="status-pill status-waspada">Belum ada data</span>'
      : sm.savingsRate >= 20
        ? '<span class="status-pill status-sehat">● Sehat</span>'
        : sm.savingsRate >= 0
          ? '<span class="status-pill status-waspada">● Waspada</span>'
          : '<span class="status-pill status-kritis">● Defisit</span>';

    return `
      ${renderMonthBar()}
      ${emptyMonthBanner}
      <section class="card card-hero">
        <div class="row-between">
          <span class="eyebrow">Kekayaan Bersih</span>
          ${statusBadge}
        </div>
        <div class="hero-amount tabular">${formatRp(nw.netWorth)}</div>
        <div class="row-gap muted tabular">
          <span>Aset ${formatRpCompact(nw.totalAssets)}</span>
          <span>•</span>
          <span>Utang ${formatRpCompact(nw.totalDebts)}</span>
          <span>•</span>
          <span class="${sm.surplus >= 0 ? 'text-lime' : 'text-coral'}">Surplus ${formatRpCompact(sm.surplus)}</span>
        </div>
      </section>

      <section class="grid-2">
        <div class="card">
          <div class="row-between">
            <div>
              <div class="muted">Total pemasukan</div>
              <div class="kpi-value tabular text-lime">${formatRp(sm.income)}</div>
            </div>
            <div class="kpi-badge badge-lime">${SVG.downLeft}</div>
          </div>
          <div class="muted tabular" style="margin-top:8px">Rasio tabungan: <strong>${formatPct(sm.savingsRate)}</strong></div>
        </div>

        <div class="card card-lavender">
          <div class="row-between">
            <div>
              <div class="muted">Total pengeluaran</div>
              <div class="kpi-value tabular">${formatRp(sm.expense)}</div>
            </div>
            <div class="kpi-badge badge-lavender">${SVG.upRight}</div>
          </div>
          <div class="muted tabular" style="margin-top:8px">${sm.txs.length} transaksi bulan ini</div>
        </div>
      </section>

      <section class="card chart-wrap">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Arus 6 Bulan Terakhir</h2>
          <div class="row-gap" style="font-size:0.75rem">
            <span class="text-lime">● Masuk</span>
            <span style="color:var(--lavender-a)">● Keluar</span>
          </div>
        </div>
        <div class="chart-tooltip tabular">
          <strong>${esc(formatMonthFull(activeBar.ym))}</strong>
          <span>
            <span class="text-lime">Masuk ${formatRpCompact(activeBar.income)}</span>
            &nbsp;•&nbsp;
            <span style="color:var(--lavender-a)">Keluar ${formatRpCompact(activeBar.expense)}</span>
          </span>
        </div>
        <div class="chart-body">
          <div class="chart-yaxis tabular">
            <span>${formatRpCompact(maxBar)}</span>
            <span>${formatRpCompact(maxBar / 2)}</span>
            <span>Rp0</span>
          </div>
          <div class="chart-bars">
            ${months.map((m) => {
              const inH = Math.max(2, Math.round((m.income / maxBar) * 156));
              const outH = Math.max(2, Math.round((m.expense / maxBar) * 156));
              const sel = m.ym === activeBar.ym ? 'selected' : '';
              return `
                <button class="bar-col ${sel}" data-chart-month="${esc(m.ym)}" type="button" aria-label="Pilih ${esc(formatMonthFull(m.ym))}">
                  <div class="bar-pair">
                    <div class="bar bar-in" style="height:${inH}px"></div>
                    <div class="bar bar-out" style="height:${outH}px"></div>
                  </div>
                  <span class="bar-label">${esc(m.label)}</span>
                </button>
              `;
            }).join('')}
          </div>
        </div>
      </section>

      <section class="card">
        <div class="row-between" style="margin-bottom:12px">
          <h2 class="section-title" style="margin:0">Pengeluaran per Kategori</h2>
          <button class="btn btn-surface btn-sm" data-nav="transactions" type="button">Lihat Semua</button>
        </div>
        <div class="list" style="gap:12px">${catHtml}</div>
      </section>
    `;
  }

  function renderTransactions() {
    const sm = getSummaryForMonth(selectedMonth);
    const q = txSearch.trim().toLowerCase();
    const filtered = sm.txs.filter((t) => {
      if (txFilterType !== 'ALL' && t.type !== txFilterType) return false;
      if (q && !`${t.note} ${t.category}`.toLowerCase().includes(q)) return false;
      return true;
    }).sort((a, b) => b.date.localeCompare(a.date));

    const accMap = Object.fromEntries(state.accounts.map((a) => [a.id, a.name]));
    const groups = {};
    for (const t of filtered) {
      if (!groups[t.date]) groups[t.date] = [];
      groups[t.date].push(t);
    }
    const latestYm = getLatestTxMonth();

    const listHtml = Object.keys(groups).length
      ? Object.entries(groups).map(([date, items]) => `
          <div class="date-group-header">${esc(formatDateId(date))}</div>
          <div class="list">
            ${items.map((t) => {
              const badge = t.type === 'INCOME'
                ? `<div class="kpi-badge badge-lime">${SVG.downLeft}</div>`
                : t.type === 'EXPENSE'
                  ? `<div class="kpi-badge badge-coral">${SVG.upRight}</div>`
                  : `<div class="kpi-badge" style="background:rgba(201,207,255,0.14);color:var(--lavender-a)">${SVG.swap}</div>`;
              const sign = t.type === 'INCOME' ? '+' : t.type === 'EXPENSE' ? '-' : '';
              const amtCls = t.type === 'INCOME' ? 'text-lime' : t.type === 'EXPENSE' ? 'text-coral' : '';
              const accInfo = t.type === 'TRANSFER'
                ? `${accMap[t.accountId] || 'Akun'} → ${accMap[t.toAccountId] || 'Akun'}`
                : (accMap[t.accountId] || 'Akun');
              return `
                <div class="list-item">
                  <div class="list-item-left">
                    ${badge}
                    <div class="list-item-meta">
                      <div class="list-item-title">${esc(t.note || t.category)}</div>
                      <div class="list-item-sub">${esc(t.category)} • ${esc(accInfo)}</div>
                    </div>
                  </div>
                  <div class="row-gap" style="gap:4px">
                    <div class="list-item-right tabular">
                      <strong class="${amtCls}">${sign}${formatRp(t.amount)}</strong>
                    </div>
                    <button class="del-btn" data-del-tx="${esc(t.id)}" aria-label="Hapus transaksi" type="button">${SVG.trash}</button>
                  </div>
                </div>
              `;
            }).join('')}
          </div>
        `).join('')
      : `<div class="card empty-state">
          <div>Belum ada transaksi yang cocok di ${esc(formatMonthFull(selectedMonth))}.</div>
          ${latestYm && latestYm !== selectedMonth
            ? `<button class="btn btn-surface btn-sm" data-jump-month="${esc(latestYm)}" type="button">Loncat ke ${esc(formatMonthFull(latestYm))}</button>`
            : `<button class="btn btn-lime btn-sm" data-action="open-add" type="button">${SVG.plus} Tambah Transaksi</button>`}
        </div>`;

    return `
      ${renderMonthBar()}
      <div class="field">
        <input class="input" id="txSearchInput" type="search" placeholder="Cari catatan atau kategori..." value="${esc(txSearch)}" />
      </div>
      <div class="chips">
        ${[
          ['ALL', 'Semua'],
          ['INCOME', 'Pemasukan'],
          ['EXPENSE', 'Pengeluaran'],
          ['TRANSFER', 'Transfer']
        ].map(([k, lbl]) => `<button class="chip ${txFilterType === k ? 'active' : ''}" data-tx-filter="${k}" type="button">${lbl}</button>`).join('')}
      </div>
      ${listHtml}
    `;
  }

  function renderSavings() {
    const nw = getNetWorthData();
    const goalsHtml = state.goals.length
      ? state.goals.map((g) => {
          const pct = g.target > 0 ? Math.min(100, (g.saved / g.target) * 100) : 0;
          return `
            <div class="card">
              <div class="row-between">
                <div>
                  <strong style="font-size:0.98rem">${esc(g.name)}</strong>
                  <div class="muted tabular">${formatRp(g.saved)} dari ${formatRp(g.target)}</div>
                </div>
                <span class="status-pill status-sehat tabular">${formatPct(pct)}</span>
              </div>
              <div class="progress-track"><div class="progress-fill" style="width:${pct.toFixed(1)}%"></div></div>
              <div class="row-gap" style="margin-top:12px">
                <button class="btn btn-lime btn-sm" data-topup-goal="${esc(g.id)}" type="button">${SVG.plus} Setor</button>
                <button class="btn btn-danger btn-sm" data-del-goal="${esc(g.id)}" type="button">Hapus</button>
              </div>
            </div>
          `;
        }).join('')
      : `<div class="card empty-state">Belum ada target tabungan.</div>`;

    const accHtml = nw.accountRows.map((a) => `
      <div class="list-item">
        <div class="list-item-left">
          <div class="kpi-badge ${a.kind === 'INVESTASI' ? 'badge-lime' : ''}" style="${a.kind === 'INVESTASI' ? '' : 'background:rgba(201,207,255,0.14);color:var(--lavender-a)'}">${a.kind === 'INVESTASI' ? SVG.trend : SVG.wallet}</div>
          <div class="list-item-meta">
            <div class="list-item-title">${esc(a.name)}</div>
            <div class="list-item-sub">${a.kind === 'INVESTASI' ? 'Investasi & Aset' : 'Kas & Rekening'}</div>
          </div>
        </div>
        <strong class="tabular ${a.balance < 0 ? 'text-coral' : ''}">${formatRp(a.balance)}</strong>
      </div>
    `).join('');

    return `
      <section class="grid-2">
        <div class="card">
          <div class="muted">Kas &amp; Rekening</div>
          <div class="kpi-value tabular">${formatRp(nw.cash)}</div>
        </div>
        <div class="card">
          <div class="muted">Investasi &amp; Aset</div>
          <div class="kpi-value tabular text-lime">${formatRp(nw.investment)}</div>
        </div>
      </section>

      <div class="row-between">
        <h2 class="section-title" style="margin:0">Target Tabungan</h2>
        <button class="btn btn-lime btn-sm" data-action="open-add-goal" type="button">${SVG.plus} Target Baru</button>
      </div>
      <div class="grid-2">${goalsHtml}</div>

      <div class="row-between">
        <h2 class="section-title" style="margin:0">Dompet &amp; Portofolio</h2>
        <button class="btn btn-surface btn-sm" data-action="open-add-account" type="button">${SVG.plus} Akun Baru</button>
      </div>
      <div class="list">${accHtml}</div>
    `;
  }

  function renderCashFlow() {
    const rows = [];
    for (let i = 5; i >= 0; i--) {
      const ym = shiftMonth(selectedMonth, -i);
      const s = getSummaryForMonth(ym);
      rows.push({ ym, ...s });
    }
    const sm = rows[rows.length - 1];
    return `
      ${renderMonthBar()}
      <section class="grid-3">
        <div class="card"><div class="muted">Arus Masuk</div><div class="kpi-value tabular text-lime">${formatRp(sm.income)}</div></div>
        <div class="card"><div class="muted">Arus Keluar</div><div class="kpi-value tabular text-coral">${formatRp(sm.expense)}</div></div>
        <div class="card"><div class="muted">Arus Bersih</div><div class="kpi-value tabular ${sm.surplus >= 0 ? 'text-lime' : 'text-coral'}">${formatRp(sm.surplus)}</div></div>
      </section>
      <div class="list">
        ${rows.reverse().map((r) => `
          <div class="list-item">
            <div>
              <strong>${esc(formatMonthFull(r.ym))}</strong>
              <div class="list-item-sub tabular">Masuk ${formatRpCompact(r.income)} • Keluar ${formatRpCompact(r.expense)}</div>
            </div>
            <div class="list-item-right tabular">
              <strong class="${r.surplus >= 0 ? 'text-lime' : 'text-coral'}">${r.surplus >= 0 ? '+' : ''}${formatRp(r.surplus)}</strong>
              <div class="list-item-sub">${formatPct(r.savingsRate)}</div>
            </div>
          </div>
        `).join('')}
      </div>
    `;
  }

  function renderBalanceSheet() {
    const nw = getNetWorthData();
    const debtHtml = state.debts.length
      ? state.debts.map((d) => `
          <div class="list-item">
            <div>
              <div class="list-item-title">${esc(d.name)}</div>
              <div class="list-item-sub tabular">Cicilan ${formatRp(d.monthlyDue)}/bln</div>
            </div>
            <div class="row-gap" style="gap:4px">
              <strong class="tabular text-coral">${formatRp(d.balance)}</strong>
              <button class="del-btn" data-del-debt="${esc(d.id)}" aria-label="Hapus utang" type="button">${SVG.trash}</button>
            </div>
          </div>
        `).join('')
      : `<div class="card empty-state">Tidak ada utang / kewajiban tercatat.</div>`;

    return `
      <section class="card card-hero">
        <div class="eyebrow">Kekayaan Bersih (Aset - Kewajiban)</div>
        <div class="hero-amount tabular">${formatRp(nw.netWorth)}</div>
        <div class="row-gap muted tabular">
          <span>Total Aset: <strong class="text-lime">${formatRp(nw.totalAssets)}</strong></span>
          <span>•</span>
          <span>Total Kewajiban: <strong class="text-coral">${formatRp(nw.totalDebts)}</strong></span>
        </div>
      </section>

      <h2 class="section-title">Aset (${nw.accountRows.length})</h2>
      <div class="list">
        ${nw.accountRows.map((a) => `
          <div class="list-item">
            <div>
              <div class="list-item-title">${esc(a.name)}</div>
              <div class="list-item-sub">${a.kind === 'INVESTASI' ? 'Investasi' : 'Kas / Bank'}</div>
            </div>
            <strong class="tabular">${formatRp(a.balance)}</strong>
          </div>
        `).join('')}
      </div>

      <div class="row-between">
        <h2 class="section-title" style="margin:0">Utang &amp; Kewajiban</h2>
        <button class="btn btn-surface btn-sm" data-action="open-add-debt" type="button">${SVG.plus} Tambah Utang</button>
      </div>
      <div class="list">${debtHtml}</div>
    `;
  }

  function renderRatios() {
    const nw = getNetWorthData();
    const sm = getSummaryForMonth(selectedMonth);
    const avgExpense = (() => {
      let sum = 0; let count = 0;
      for (let i = 0; i < 3; i++) {
        const s = getSummaryForMonth(shiftMonth(selectedMonth, -i));
        if (s.expense > 0) { sum += s.expense; count++; }
      }
      return count > 0 ? Math.round(sum / count) : 0;
    })();
    const monthlyDebt = state.debts.reduce((s, d) => s + Math.round(d.monthlyDue || 0), 0);

    const savingsRatio = sm.income > 0 ? (sm.surplus / sm.income) * 100 : NaN;
    const emergencyMonths = avgExpense > 0 ? nw.cash / avgExpense : NaN;
    const debtRatio = nw.totalAssets > 0 ? (nw.totalDebts / nw.totalAssets) * 100 : NaN;
    const dsr = sm.income > 0 ? (monthlyDebt / sm.income) * 100 : NaN;
    const investRatio = nw.totalAssets > 0 ? (nw.investment / nw.totalAssets) * 100 : NaN;

    const cards = [
      {
        title: 'Rasio Tabungan',
        value: formatPct(savingsRatio),
        target: 'Target ≥ 20%',
        status: !Number.isFinite(savingsRatio) ? 'waspada' : savingsRatio >= 20 ? 'sehat' : savingsRatio >= 0 ? 'waspada' : 'kritis',
        desc: 'Persentase pemasukan yang berhasil disimpan bulan ini.'
      },
      {
        title: 'Dana Darurat (Likuiditas)',
        value: Number.isFinite(emergencyMonths) ? `${emergencyMonths.toLocaleString('id-ID', { maximumFractionDigits: 1 })} bln` : 'N/A',
        target: 'Target ≥ 6 bulan',
        status: !Number.isFinite(emergencyMonths) ? 'waspada' : emergencyMonths >= 6 ? 'sehat' : emergencyMonths >= 3 ? 'waspada' : 'kritis',
        desc: 'Lama kas/bank dapat menutup rata-rata pengeluaran bulanan.'
      },
      {
        title: 'Rasio Utang terhadap Aset',
        value: formatPct(debtRatio),
        target: 'Target ≤ 35%',
        status: !Number.isFinite(debtRatio) ? 'waspada' : debtRatio <= 35 ? 'sehat' : debtRatio <= 60 ? 'waspada' : 'kritis',
        desc: 'Porsi total aset yang dibiayai dari utang/cicilan.'
      },
      {
        title: 'Beban Cicilan (DSR)',
        value: formatPct(dsr),
        target: 'Target ≤ 30%',
        status: !Number.isFinite(dsr) ? 'waspada' : dsr <= 30 ? 'sehat' : dsr <= 40 ? 'waspada' : 'kritis',
        desc: 'Porsi pemasukan bulanan untuk membayar cicilan utang.'
      },
      {
        title: 'Porsi Aset Investasi',
        value: formatPct(investRatio),
        target: 'Target ≥ 30%',
        status: !Number.isFinite(investRatio) ? 'waspada' : investRatio >= 30 ? 'sehat' : investRatio >= 15 ? 'waspada' : 'kritis',
        desc: 'Bagian kekayaan yang ditempatkan di instrumen produktif.'
      }
    ];

    return `
      ${renderMonthBar()}
      <div class="grid-2">
        ${cards.map((c) => `
          <div class="card">
            <div class="row-between">
              <strong style="font-size:0.95rem">${esc(c.title)}</strong>
              <span class="status-pill status-${c.status}">${c.status === 'sehat' ? 'Sehat' : c.status === 'waspada' ? 'Waspada' : 'Kritis'}</span>
            </div>
            <div class="kpi-value tabular">${esc(c.value)}</div>
            <div class="muted" style="margin-top:4px"><strong>${esc(c.target)}</strong> • ${esc(c.desc)}</div>
          </div>
        `).join('')}
      </div>
    `;
  }

  function renderSettings() {
    const online = typeof navigator !== 'undefined' ? navigator.onLine : true;
    const pending = cloudStatus.pendingCount || 0;
    const syncStateText = cloudStatus.signedIn
      ? (cloudStatus.syncing
          ? 'Sedang menyinkronkan ke Firebase Firestore...'
          : (!online
              ? `Offline — ${pending} perubahan tersimpan lokal dan akan otomatis terkirim saat internet aktif.`
              : (pending > 0
                  ? `${pending} perubahan menunggu dikirim ke cloud.`
                  : (cloudStatus.lastSyncTime
                      ? `Tersinkron otomatis pukul ${cloudStatus.lastSyncTime}.`
                      : 'Terhubung ke Firebase Firestore.'))))
      : 'Masuk dengan akun Google agar data lokal Anda otomatis tersinkron ke HP Android & perangkat lain.';
    const errorHtml = cloudStatus.lastError
      ? `<div class="banner-warn" style="margin-top:10px"><span>${esc(cloudStatus.lastError)}</span></div>`
      : '';
    const cloudCardHtml = `
      <section class="card">
        <div class="row-between">
          <h2 class="section-title" style="margin:0">Sinkronisasi Cloud (Firestore)</h2>
          <span class="status-pill ${cloudStatus.signedIn ? (online ? 'status-sehat' : 'status-waspada') : 'status-waspada'}">
            ${cloudStatus.signedIn ? (online ? 'Aktif' : 'Offline') : 'Lokal'}
          </span>
        </div>
        <p class="muted" style="margin:8px 0 4px">
          ${cloudStatus.signedIn ? `Akun: <strong>${esc(cloudStatus.email || 'Akun Google')}</strong>` : 'Mode offline-first: semua perubahan tetap tersimpan di perangkat meski tanpa internet.'}
        </p>
        <p class="muted" style="margin:0 0 12px">${esc(syncStateText)}</p>
        <div class="row-gap">
          ${cloudStatus.signedIn
            ? `<button class="btn btn-lime" id="btnCloudSyncNow" type="button" ${cloudStatus.syncing ? 'disabled' : ''}>${cloudStatus.syncing ? 'Menyinkronkan...' : 'Sinkronkan Sekarang'}</button>
               <button class="btn btn-surface" id="btnCloudSignOut" type="button">Keluar Akun</button>`
            : `<button class="btn btn-lime" id="btnCloudSignIn" type="button">Masuk dengan Google</button>`}
        </div>
        ${errorHtml}
      </section>
    `;

    return `
      ${cloudCardHtml}

      <section class="card">
        <h2 class="section-title" style="margin-top:0">Pasang di HP Android &amp; Windows</h2>
        <p class="muted" style="margin:6px 0 12px">
          NeracaKu Web berjalan penuh secara <strong>offline-first</strong>: data langsung disimpan lokal dan disinkronkan ulang ke cloud saat internet tersedia.
        </p>
        <div class="row-gap">
          <button class="btn btn-surface" id="settingsInstallBtn" type="button">${SVG.plus} Instal ke Layar Utama / Desktop</button>
        </div>
        <ul class="muted" style="margin:12px 0 0;padding-left:18px;display:flex;flex-direction:column;gap:6px">
          <li><strong>Android (Chrome):</strong> ketuk ikon menu ⋮ → <em>Tambahkan ke layar utama / Instal aplikasi</em>.</li>
          <li><strong>Windows (Edge / Chrome):</strong> klik ikon instal di ujung kanan kolom alamat → <em>Instal NeracaKu</em>.</li>
        </ul>
      </section>

      <section class="card">
        <h2 class="section-title" style="margin-top:0">Cadangan &amp; Ekspor Data</h2>
        <p class="muted" style="margin:6px 0 12px">Simpan salinan JSON untuk pemulihan atau CSV untuk dibuka di Excel / Google Sheets.</p>
        <div class="row-gap">
          <button class="btn btn-surface" data-action="export-json" type="button">Ekspor JSON</button>
          <button class="btn btn-surface" data-action="export-csv" type="button">Ekspor CSV</button>
          <label class="btn btn-surface" style="cursor:pointer">
            Impor JSON
            <input id="importJsonInput" type="file" accept="application/json" style="display:none" />
          </label>
        </div>
      </section>

      <section class="card">
        <h2 class="section-title" style="margin-top:0">Data Demo &amp; Reset</h2>
        <p class="muted" style="margin:6px 0 12px">Status saat ini: <strong>${state.isDemo ? 'Memuat Data Demo' : 'Data Pribadi'}</strong> (${state.transactions.length} transaksi).</p>
        <div class="row-gap">
          <button class="btn btn-surface" data-action="load-demo" type="button">Muat Ulang Data Demo</button>
          <button class="btn btn-danger" data-action="clear-all" type="button">Hapus Semua Data</button>
        </div>
      </section>
    `;
  }

  function render() {
    document.getElementById('pageTitle').textContent = VIEW_TITLES[currentView] || 'NeracaKu';
    document.querySelectorAll('[data-nav]').forEach((el) => {
      el.classList.toggle('active', el.getAttribute('data-nav') === currentView);
    });
    const backBtn = document.getElementById('btnBack');
    if (backBtn) backBtn.style.opacity = currentView === 'analytics' ? '0.45' : '1';

    const content = document.getElementById('appContent');
    if (currentView === 'analytics') content.innerHTML = renderAnalytics();
    else if (currentView === 'transactions') content.innerHTML = renderTransactions();
    else if (currentView === 'savings') content.innerHTML = renderSavings();
    else if (currentView === 'cashflow') content.innerHTML = renderCashFlow();
    else if (currentView === 'balance') content.innerHTML = renderBalanceSheet();
    else if (currentView === 'ratios') content.innerHTML = renderRatios();
    else if (currentView === 'settings') content.innerHTML = renderSettings();

    const searchInput = document.getElementById('txSearchInput');
    if (searchInput) {
      searchInput.addEventListener('input', (e) => {
        const pos = e.target.selectionStart;
        txSearch = e.target.value;
        render();
        const next = document.getElementById('txSearchInput');
        if (next) {
          next.focus();
          next.setSelectionRange(pos, pos);
        }
      });
    }

    const importInput = document.getElementById('importJsonInput');
    if (importInput) {
      importInput.addEventListener('change', handleImportJson);
    }

    const settingsInstallBtn = document.getElementById('settingsInstallBtn');
    if (settingsInstallBtn) {
      settingsInstallBtn.addEventListener('click', triggerInstallPrompt);
    }

    const signInBtn = document.getElementById('btnCloudSignIn');
    if (signInBtn) {
      signInBtn.addEventListener('click', async () => {
        if (!window.NeracaKuCloud) return showToast('Modul cloud belum siap');
        try {
          await window.NeracaKuCloud.signInWithGoogle();
          showToast('Berhasil masuk ke Google');
        } catch (err) {
          showToast(err && err.message ? err.message : 'Gagal masuk dengan Google');
        }
      });
    }

    const syncNowBtn = document.getElementById('btnCloudSyncNow');
    if (syncNowBtn) {
      syncNowBtn.addEventListener('click', async () => {
        if (!window.NeracaKuCloud) return;
        const res = await window.NeracaKuCloud.pushFullLocalState(state);
        if (!navigator.onLine) showToast('Offline — perubahan masuk antrean lokal');
        else if (res && res.ok) showToast(`Sinkronisasi selesai (${res.synced || 0} data)`);
        else showToast('Sebagian data tertunda, akan dicoba lagi');
      });
    }

    const signOutBtn = document.getElementById('btnCloudSignOut');
    if (signOutBtn) {
      signOutBtn.addEventListener('click', async () => {
        if (!window.NeracaKuCloud) return;
        await window.NeracaKuCloud.signOut();
        showToast('Keluar dari akun cloud');
      });
    }
  }

  // Modals
  function openQuickAddModal() {
    const accOpts = state.accounts.map((a) => `<option value="${esc(a.id)}">${esc(a.name)}</option>`).join('');
    const today = jakartaTodayIso();
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0;font-size:1.1rem">Tambah Transaksi</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button" aria-label="Tutup">✕</button>
      </div>
      <div class="field">
        <label for="nlInput">Input Cepat Bahasa Alami</label>
        <div class="row-gap" style="flex-wrap:nowrap">
          <input class="input" id="nlInput" placeholder="Contoh: makan siang 35rb atau gaji 8,5jt" />
          <button class="btn btn-surface btn-sm" id="nlParseBtn" type="button" style="white-space:nowrap">Isi</button>
        </div>
      </div>
      <div class="chips" id="typeChips">
        <button class="chip active" data-pick-type="EXPENSE" type="button">Pengeluaran</button>
        <button class="chip" data-pick-type="INCOME" type="button">Pemasukan</button>
        <button class="chip" data-pick-type="TRANSFER" type="button">Transfer</button>
      </div>
      <form id="txForm" class="form-grid">
        <div class="field">
          <label for="txAmount">Nominal (Rp)</label>
          <input class="input tabular" id="txAmount" inputmode="numeric" placeholder="50.000" required />
        </div>
        <div class="field">
          <label for="txDate">Tanggal</label>
          <input class="input" id="txDate" type="date" value="${today}" required />
        </div>
        <div class="field" id="catField">
          <label for="txCategory">Kategori</label>
          <select class="select" id="txCategory">${EXPENSE_CATEGORIES.map((c) => `<option>${esc(c)}</option>`).join('')}</select>
        </div>
        <div class="field">
          <label for="txAccount" id="txAccountLabel">Dari Akun</label>
          <select class="select" id="txAccount">${accOpts}</select>
        </div>
        <div class="field hidden" id="toAccField">
          <label for="txToAccount">Ke Akun</label>
          <select class="select" id="txToAccount">${accOpts}</select>
        </div>
        <div class="field" style="grid-column:1 / -1">
          <label for="txNote">Catatan</label>
          <input class="input" id="txNote" placeholder="Contoh: Kopi & roti pagi" />
        </div>
        <button class="btn btn-lime btn-block" style="grid-column:1 / -1" type="submit">Simpan Transaksi</button>
      </form>
    `, (sheet) => {
      let pickedType = 'EXPENSE';
      const syncTypeUi = () => {
        sheet.querySelectorAll('[data-pick-type]').forEach((b) => {
          b.classList.toggle('active', b.getAttribute('data-pick-type') === pickedType);
        });
        const catSel = sheet.querySelector('#txCategory');
        const catField = sheet.querySelector('#catField');
        const toAccField = sheet.querySelector('#toAccField');
        const accLabel = sheet.querySelector('#txAccountLabel');
        if (pickedType === 'TRANSFER') {
          catField.classList.add('hidden');
          toAccField.classList.remove('hidden');
          accLabel.textContent = 'Dari Akun';
          const toSel = sheet.querySelector('#txToAccount');
          if (state.accounts.length > 1 && toSel.value === sheet.querySelector('#txAccount').value) {
            toSel.selectedIndex = 1;
          }
        } else {
          catField.classList.remove('hidden');
          toAccField.classList.add('hidden');
          accLabel.textContent = pickedType === 'INCOME' ? 'Masuk ke Akun' : 'Dari Akun';
          const list = pickedType === 'INCOME' ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
          catSel.innerHTML = list.map((c) => `<option>${esc(c)}</option>`).join('');
        }
      };

      sheet.querySelectorAll('[data-pick-type]').forEach((btn) => {
        btn.addEventListener('click', () => {
          pickedType = btn.getAttribute('data-pick-type');
          syncTypeUi();
        });
      });

      sheet.querySelector('#nlParseBtn').addEventListener('click', () => {
        const parsed = parseNaturalInput(sheet.querySelector('#nlInput').value);
        if (!parsed) {
          showToast('Tulis nominal dulu, misal: kopi 25rb');
          return;
        }
        pickedType = parsed.type;
        syncTypeUi();
        sheet.querySelector('#txAmount').value = parsed.amount.toLocaleString('id-ID');
        sheet.querySelector('#txCategory').value = parsed.category;
        sheet.querySelector('#txNote').value = parsed.note;
        showToast('Berhasil diisi otomatis!');
      });

      sheet.querySelector('#txForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const amount = parseAmountId(sheet.querySelector('#txAmount').value);
        if (amount <= 0) {
          showToast('Nominal harus lebih dari Rp0');
          return;
        }
        const date = sheet.querySelector('#txDate').value || today;
        const accountId = sheet.querySelector('#txAccount').value;
        const toAccountId = pickedType === 'TRANSFER' ? sheet.querySelector('#txToAccount').value : null;
        if (pickedType === 'TRANSFER' && accountId === toAccountId) {
          showToast('Akun tujuan transfer harus berbeda');
          return;
        }
        const category = pickedType === 'TRANSFER' ? 'Transfer' : sheet.querySelector('#txCategory').value;
        const note = sheet.querySelector('#txNote').value.trim() || category;

        const newTx = { id: uid('tx'), date, type: pickedType, amount, category, note, accountId, toAccountId };
        const next = {
          ...state,
          isDemo: false,
          transactions: [newTx, ...state.transactions]
        };
        selectedMonth = date.slice(0, 7);
        selectedChartMonth = selectedMonth;
        saveState(next);
        queueCloud({ collection: 'transactions', id: newTx.id, action: 'upsert', data: newTx });
        closeModal();
        render();
        showToast(navigator.onLine && cloudStatus.signedIn ? 'Transaksi tersimpan & disinkronkan' : 'Transaksi tersimpan lokal');
      });
    });
  }

  function openMenuModal() {
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0;font-size:1.1rem">Menu NeracaKu</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button" aria-label="Tutup">✕</button>
      </div>
      <div class="menu-grid">
        <button class="menu-tile" data-menu-nav="cashflow" type="button">${SVG.trend}<span>Arus Kas</span></button>
        <button class="menu-tile" data-menu-nav="balance" type="button">${SVG.scale}<span>Neraca</span></button>
        <button class="menu-tile" data-menu-nav="ratios" type="button">${SVG.ratio}<span>Rasio Sehat</span></button>
        <button class="menu-tile" data-menu-nav="savings" type="button">${SVG.wallet}<span>Tabungan</span></button>
        <button class="menu-tile" data-menu-nav="settings" type="button">${SVG.settings}<span>Setelan</span></button>
      </div>
    `, (sheet) => {
      sheet.querySelectorAll('[data-menu-nav]').forEach((b) => {
        b.addEventListener('click', () => {
          currentView = b.getAttribute('data-menu-nav');
          closeModal();
          render();
        });
      });
    });
  }

  function openMonthPicker() {
    let year = Number(selectedMonth.split('-')[0]);
    const renderPicker = (sheet) => {
      const curM = Number(selectedMonth.split('-')[1]);
      const curY = Number(selectedMonth.split('-')[0]);
      sheet.innerHTML = `
        <div class="row-between">
          <button class="icon-btn" id="yrPrev" type="button" aria-label="Tahun sebelumnya">${SVG.chevronLeft}</button>
          <strong style="font-size:1.1rem" class="tabular">${year}</strong>
          <button class="icon-btn" id="yrNext" type="button" aria-label="Tahun berikutnya">${SVG.chevronRight}</button>
        </div>
        <div class="month-grid">
          ${MONTHS_ID.map((m, idx) => {
            const active = year === curY && idx + 1 === curM ? 'active' : '';
            return `<button class="month-cell ${active}" data-pick-m="${idx + 1}" type="button">${m}</button>`;
          }).join('')}
        </div>
        <button class="btn btn-surface btn-block" id="pickToday" type="button">Kembali ke Bulan Ini</button>
      `;
      sheet.querySelector('#yrPrev').addEventListener('click', () => { year--; renderPicker(sheet); });
      sheet.querySelector('#yrNext').addEventListener('click', () => { year++; renderPicker(sheet); });
      sheet.querySelector('#pickToday').addEventListener('click', () => {
        selectedMonth = currentMonthKey();
        selectedChartMonth = selectedMonth;
        closeModal();
        render();
      });
      sheet.querySelectorAll('[data-pick-m]').forEach((btn) => {
        btn.addEventListener('click', () => {
          const mm = String(btn.getAttribute('data-pick-m')).padStart(2, '0');
          selectedMonth = `${year}-${mm}`;
          selectedChartMonth = selectedMonth;
          closeModal();
          render();
        });
      });
    };
    openModal('', renderPicker);
  }

  function openAddGoalModal() {
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">Target Tabungan Baru</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="goalForm" class="form-grid">
        <div class="field" style="grid-column:1 / -1">
          <label for="gName">Nama Target</label>
          <input class="input" id="gName" placeholder="Contoh: Dana Pendidikan" required />
        </div>
        <div class="field">
          <label for="gTarget">Target (Rp)</label>
          <input class="input tabular" id="gTarget" inputmode="numeric" placeholder="10.000.000" required />
        </div>
        <div class="field">
          <label for="gSaved">Sudah Terkumpul (Rp)</label>
          <input class="input tabular" id="gSaved" inputmode="numeric" value="0" />
        </div>
        <button class="btn btn-lime btn-block" style="grid-column:1 / -1" type="submit">Simpan Target</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#goalForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const name = sheet.querySelector('#gName').value.trim();
        const target = parseAmountId(sheet.querySelector('#gTarget').value);
        const saved = parseAmountId(sheet.querySelector('#gSaved').value);
        if (!name || target <= 0) return showToast('Nama dan target wajib diisi');
        const newGoal = { id: uid('goal'), name, target, saved };
        saveState({ ...state, isDemo: false, goals: [...state.goals, newGoal] });
        queueCloud({ collection: 'goals', id: newGoal.id, action: 'upsert', data: newGoal });
        closeModal(); render(); showToast('Target ditambahkan');
      });
    });
  }

  function openTopupGoalModal(goalId) {
    const goal = state.goals.find((g) => g.id === goalId);
    if (!goal) return;
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">Setor ke ${esc(goal.name)}</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="topupForm" class="form-grid">
        <div class="field" style="grid-column:1 / -1">
          <label for="topupAmt">Nominal Setoran (Rp)</label>
          <input class="input tabular" id="topupAmt" inputmode="numeric" placeholder="500.000" required />
        </div>
        <button class="btn btn-lime btn-block" style="grid-column:1 / -1" type="submit">Simpan Setoran</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#topupForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const amt = parseAmountId(sheet.querySelector('#topupAmt').value);
        if (amt <= 0) return showToast('Nominal harus > Rp0');
        const goals = state.goals.map((g) => g.id === goalId ? { ...g, saved: g.saved + amt } : g);
        const updatedGoal = goals.find((g) => g.id === goalId);
        saveState({ ...state, isDemo: false, goals });
        if (updatedGoal) queueCloud({ collection: 'goals', id: updatedGoal.id, action: 'upsert', data: updatedGoal });
        closeModal(); render(); showToast('Setoran tercatat');
      });
    });
  }

  function openAddAccountModal() {
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">Akun / Aset Baru</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="accForm" class="form-grid">
        <div class="field" style="grid-column:1 / -1">
          <label for="aName">Nama Akun / Investasi</label>
          <input class="input" id="aName" placeholder="Contoh: Bank Mandiri / Saham BBCA" required />
        </div>
        <div class="field">
          <label for="aKind">Jenis</label>
          <select class="select" id="aKind">
            <option value="KAS">Kas &amp; Rekening</option>
            <option value="INVESTASI">Investasi &amp; Aset</option>
          </select>
        </div>
        <div class="field">
          <label for="aBal">Saldo Awal (Rp)</label>
          <input class="input tabular" id="aBal" inputmode="numeric" value="0" />
        </div>
        <button class="btn btn-lime btn-block" style="grid-column:1 / -1" type="submit">Simpan Akun</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#accForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const name = sheet.querySelector('#aName').value.trim();
        const kind = sheet.querySelector('#aKind').value;
        const openingBalance = parseAmountId(sheet.querySelector('#aBal').value);
        if (!name) return showToast('Nama akun wajib diisi');
        const newAcc = { id: uid('acc'), name, kind, openingBalance };
        saveState({ ...state, isDemo: false, accounts: [...state.accounts, newAcc] });
        queueCloud({ collection: 'accounts', id: newAcc.id, action: 'upsert', data: newAcc });
        closeModal(); render(); showToast('Akun ditambahkan');
      });
    });
  }

  function openAddDebtModal() {
    openModal(`
      <div class="row-between">
        <h2 class="section-title" style="margin:0">Tambah Utang / Cicilan</h2>
        <button class="icon-btn" style="width:40px;height:40px" data-action="close-modal" type="button">✕</button>
      </div>
      <form id="debtForm" class="form-grid">
        <div class="field" style="grid-column:1 / -1">
          <label for="dName">Nama Kewajiban</label>
          <input class="input" id="dName" placeholder="Contoh: KPR / Kartu Kredit" required />
        </div>
        <div class="field">
          <label for="dBal">Sisa Pokok (Rp)</label>
          <input class="input tabular" id="dBal" inputmode="numeric" required />
        </div>
        <div class="field">
          <label for="dDue">Cicilan / Bulan (Rp)</label>
          <input class="input tabular" id="dDue" inputmode="numeric" value="0" />
        </div>
        <button class="btn btn-lime btn-block" style="grid-column:1 / -1" type="submit">Simpan Utang</button>
      </form>
    `, (sheet) => {
      sheet.querySelector('#debtForm').addEventListener('submit', (e) => {
        e.preventDefault();
        const name = sheet.querySelector('#dName').value.trim();
        const balance = parseAmountId(sheet.querySelector('#dBal').value);
        const monthlyDue = parseAmountId(sheet.querySelector('#dDue').value);
        if (!name || balance <= 0) return showToast('Nama dan sisa pokok wajib diisi');
        const newDebt = { id: uid('debt'), name, balance, monthlyDue };
        saveState({ ...state, isDemo: false, debts: [...state.debts, newDebt] });
        queueCloud({ collection: 'debts', id: newDebt.id, action: 'upsert', data: newDebt });
        closeModal(); render(); showToast('Kewajiban ditambahkan');
      });
    });
  }

  // Export / Import
  function downloadFile(name, content, type) {
    const blob = new Blob([content], { type });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = name;
    document.body.appendChild(a);
    a.click();
    a.remove();
    URL.revokeObjectURL(url);
  }

  function exportJson() {
    downloadFile(`neracaku-backup-${jakartaTodayIso()}.json`, JSON.stringify(state, null, 2), 'application/json');
    showToast('Backup JSON diunduh');
  }

  function exportCsv() {
    const accMap = Object.fromEntries(state.accounts.map((a) => [a.id, a.name]));
    const rows = [['Tanggal', 'Jenis', 'Kategori', 'Catatan', 'Nominal', 'Akun', 'Akun Tujuan']];
    for (const t of state.transactions) {
      rows.push([
        t.date,
        t.type,
        t.category,
        String(t.note || '').replace(/"/g, '""'),
        t.amount,
        accMap[t.accountId] || '',
        accMap[t.toAccountId] || ''
      ]);
    }
    const csv = rows.map((r) => r.map((c) => `"${c}"`).join(',')).join('\n');
    downloadFile(`neracaku-transaksi-${jakartaTodayIso()}.csv`, csv, 'text/csv;charset=utf-8');
    showToast('Ekspor CSV diunduh');
  }

  function handleImportJson(e) {
    const file = e.target.files?.[0];
    if (!file) return;
    const reader = new FileReader();
    reader.onload = () => {
      try {
        const parsed = JSON.parse(String(reader.result));
        if (!Array.isArray(parsed.accounts) || !Array.isArray(parsed.transactions)) throw new Error();
        saveState(parsed);
        if (cloudStatus.signedIn && window.NeracaKuCloud) {
          window.NeracaKuCloud.pushFullLocalState(parsed);
        }
        render();
        showToast('Backup berhasil dipulihkan');
      } catch (_) {
        showToast('File JSON tidak valid');
      }
    };
    reader.readAsText(file);
  }

  // PWA Install Prompt
  window.addEventListener('beforeinstallprompt', (e) => {
    e.preventDefault();
    deferredInstallPrompt = e;
    document.getElementById('installBanner')?.classList.remove('hidden');
    document.getElementById('sidebarInstallBtn')?.classList.remove('hidden');
  });

  window.addEventListener('appinstalled', () => {
    deferredInstallPrompt = null;
    document.getElementById('installBanner')?.classList.add('hidden');
    document.getElementById('sidebarInstallBtn')?.classList.add('hidden');
    showToast('NeracaKu terpasang!');
  });

  async function triggerInstallPrompt() {
    if (deferredInstallPrompt) {
      deferredInstallPrompt.prompt();
      await deferredInstallPrompt.userChoice;
      deferredInstallPrompt = null;
      document.getElementById('installBanner')?.classList.add('hidden');
    } else {
      showToast('Di Chrome/Edge: klik menu ⋮ → Instal aplikasi / Tambahkan ke layar utama');
    }
  }

  // Global Event Delegation
  document.addEventListener('click', (e) => {
    const t = e.target;
    if (t.id === 'modalBackdrop') return closeModal();

    const navEl = t.closest('[data-nav]');
    if (navEl) {
      currentView = navEl.getAttribute('data-nav');
      render();
      window.scrollTo({ top: 0, behavior: 'smooth' });
      return;
    }

    const actionEl = t.closest('[data-action]');
    if (actionEl) {
      const act = actionEl.getAttribute('data-action');
      if (act === 'open-add') return openQuickAddModal();
      if (act === 'open-menu') return openMenuModal();
      if (act === 'open-month-picker') return openMonthPicker();
      if (act === 'open-add-goal') return openAddGoalModal();
      if (act === 'open-add-account') return openAddAccountModal();
      if (act === 'open-add-debt') return openAddDebtModal();
      if (act === 'close-modal') return closeModal();
      if (act === 'export-json') return exportJson();
      if (act === 'export-csv') return exportCsv();
      if (act === 'load-demo') {
        const prev = state;
        const demo = buildDemoState();
        saveState(demo);
        if (cloudStatus.signedIn && window.NeracaKuCloud) {
          ['accounts', 'goals', 'debts', 'transactions'].forEach((col) => {
            (prev[col] || []).forEach((item) => queueCloud({ collection: col, id: item.id, action: 'delete' }));
          });
          window.NeracaKuCloud.pushFullLocalState(demo);
        }
        selectedMonth = currentMonthKey();
        selectedChartMonth = selectedMonth;
        render();
        return showToast('Data demo dimuat ulang');
      }
      if (act === 'clear-all') {
        if (confirm('Hapus semua transaksi, target, dan utang dari perangkat ini?')) {
          const prev = state;
          const empty = buildEmptyState();
          saveState(empty);
          if (cloudStatus.signedIn && window.NeracaKuCloud) {
            ['goals', 'debts', 'transactions'].forEach((col) => {
              (prev[col] || []).forEach((item) => queueCloud({ collection: col, id: item.id, action: 'delete' }));
            });
            (prev.accounts || []).forEach((item) => queueCloud({ collection: 'accounts', id: item.id, action: 'delete' }));
            (empty.accounts || []).forEach((item) => queueCloud({ collection: 'accounts', id: item.id, action: 'upsert', data: item }));
          }
          render();
          showToast('Semua data dihapus');
        }
        return;
      }
    }

    const shiftEl = t.closest('[data-month-shift]');
    if (shiftEl) {
      selectedMonth = shiftMonth(selectedMonth, Number(shiftEl.getAttribute('data-month-shift')));
      selectedChartMonth = selectedMonth;
      return render();
    }

    const jumpEl = t.closest('[data-jump-month]');
    if (jumpEl) {
      selectedMonth = jumpEl.getAttribute('data-jump-month');
      selectedChartMonth = selectedMonth;
      return render();
    }

    const chartEl = t.closest('[data-chart-month]');
    if (chartEl) {
      selectedChartMonth = chartEl.getAttribute('data-chart-month');
      return render();
    }

    const filtEl = t.closest('[data-tx-filter]');
    if (filtEl) {
      txFilterType = filtEl.getAttribute('data-tx-filter');
      return render();
    }

    const delTxEl = t.closest('[data-del-tx]');
    if (delTxEl) {
      const id = delTxEl.getAttribute('data-del-tx');
      saveState({ ...state, transactions: state.transactions.filter((x) => x.id !== id) });
      queueCloud({ collection: 'transactions', id, action: 'delete' });
      render();
      return showToast('Transaksi dihapus');
    }

    const topupEl = t.closest('[data-topup-goal]');
    if (topupEl) return openTopupGoalModal(topupEl.getAttribute('data-topup-goal'));

    const delGoalEl = t.closest('[data-del-goal]');
    if (delGoalEl) {
      const id = delGoalEl.getAttribute('data-del-goal');
      saveState({ ...state, goals: state.goals.filter((g) => g.id !== id) });
      queueCloud({ collection: 'goals', id, action: 'delete' });
      render();
      return showToast('Target dihapus');
    }

    const delDebtEl = t.closest('[data-del-debt]');
    if (delDebtEl) {
      const id = delDebtEl.getAttribute('data-del-debt');
      saveState({ ...state, debts: state.debts.filter((d) => d.id !== id) });
      queueCloud({ collection: 'debts', id, action: 'delete' });
      render();
      return showToast('Utang dihapus');
    }
  });

  document.getElementById('btnBack').addEventListener('click', () => {
    currentView = 'analytics';
    render();
  });
  document.getElementById('installBannerBtn').addEventListener('click', triggerInstallPrompt);
  document.getElementById('sidebarInstallBtn').addEventListener('click', triggerInstallPrompt);

  window.addEventListener('online', updateSyncLabel);
  window.addEventListener('offline', updateSyncLabel);

  // Register Service Worker
  if ('serviceWorker' in navigator) {
    window.addEventListener('load', () => {
      navigator.serviceWorker.register('./sw.js').catch(() => {});
    });
  }

  function normalizeRemoteDoc(colName, d) {
    if (colName === 'accounts') {
      return {
        id: d.id,
        name: String(d.name || 'Akun'),
        kind: d.kind === 'INVESTASI' ? 'INVESTASI' : 'KAS',
        openingBalance: Math.round(Number(d.openingBalance) || 0)
      };
    }
    if (colName === 'transactions') {
      return {
        id: d.id,
        date: /^\d{4}-\d{2}-\d{2}$/.test(d.date || '') ? d.date : jakartaTodayIso(),
        type: ['INCOME', 'EXPENSE', 'TRANSFER'].includes(d.txType || d.type) ? (d.txType || d.type) : 'EXPENSE',
        amount: Math.max(0, Math.round(Number(d.amount) || 0)),
        category: String(d.category || 'Lainnya'),
        note: String(d.note || ''),
        accountId: String(d.accountId || ''),
        toAccountId: d.toAccountId ? String(d.toAccountId) : null
      };
    }
    if (colName === 'goals') {
      return {
        id: d.id,
        name: String(d.name || 'Target'),
        target: Math.max(0, Math.round(Number(d.target) || 0)),
        saved: Math.max(0, Math.round(Number(d.saved) || 0))
      };
    }
    if (colName === 'debts') {
      return {
        id: d.id,
        name: String(d.name || 'Utang'),
        balance: Math.max(0, Math.round(Number(d.balance) || 0)),
        monthlyDue: Math.max(0, Math.round(Number(d.monthlyDue) || 0))
      };
    }
    return d;
  }

  function handleRemoteMerge(colName, items) {
    if (!['accounts', 'transactions', 'goals', 'debts'].includes(colName)) return;
    const pendingOps = (window.NeracaKuCloud && typeof window.NeracaKuCloud.getPendingOps === 'function')
      ? window.NeracaKuCloud.getPendingOps().filter((op) => op.collection === colName)
      : [];
    const currentList = Array.isArray(state[colName]) ? state[colName] : [];

    // Do not wipe local demo or pending offline data when remote collection is still empty
    if (items.length === 0 && currentList.length > 0 && (state.isDemo || pendingOps.length > 0)) {
      return;
    }

    const byId = new Map();
    items.forEach((raw) => {
      const doc = normalizeRemoteDoc(colName, raw);
      byId.set(doc.id, doc);
    });

    // Preserve local unsynced pending edits/deletes on top of remote snapshot
    pendingOps.forEach((op) => {
      if (op.action === 'delete') {
        byId.delete(op.id);
      } else if (op.data) {
        byId.set(op.id, normalizeRemoteDoc(colName, { id: op.id, ...op.data }));
      }
    });

    let merged = Array.from(byId.values());
    if (colName === 'transactions') {
      merged.sort((a, b) => b.date.localeCompare(a.date));
    }

    const prevJson = JSON.stringify(currentList);
    const nextJson = JSON.stringify(merged);
    if (prevJson === nextJson && !state.isDemo) return;

    saveState({
      ...state,
      isDemo: items.length > 0 ? false : state.isDemo,
      [colName]: merged
    });
    render();
  }

  if (window.NeracaKuCloud && typeof window.NeracaKuCloud.init === 'function') {
    window.NeracaKuCloud.init({
      onStateChange(nextStatus) {
        cloudStatus = { ...cloudStatus, ...nextStatus };
        updateSyncLabel();
        if (currentView === 'settings') render();
      },
      onRemoteMerge: handleRemoteMerge
    });
  }

  updateSyncLabel();
  render();
})();
