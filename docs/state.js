// NeracaKu v4 — Domain State, Migration, Accounting Engine & Helpers
(() => {
  'use strict';

  const STORAGE_KEY = 'neracaku_pwa_state_v1';
  const THEME_KEY = 'neracaku_theme_v1';
  const MONTHS_ID = ['Jan', 'Feb', 'Mar', 'Apr', 'Mei', 'Jun', 'Jul', 'Agu', 'Sep', 'Okt', 'Nov', 'Des'];
  const MONTHS_FULL_ID = [
    'Januari', 'Februari', 'Maret', 'April', 'Mei', 'Juni',
    'Juli', 'Agustus', 'September', 'Oktober', 'November', 'Desember'
  ];

  const ACCOUNT_GROUP_META = {
    CASH: { label: 'Tunai / Kas', short: 'Kas', isLiability: false },
    BANK: { label: 'Bank', short: 'Bank', isLiability: false },
    EWALLET: { label: 'E-Wallet', short: 'E-Wallet', isLiability: false },
    RDN: { label: 'RDN / Kas Investasi', short: 'RDN', isLiability: false },
    LIABILITY_CARD: { label: 'PayLater / Kartu Kredit', short: 'PayLater/CC', isLiability: true }
  };

  const PRESET_ACCOUNTS = [
    // Tunai / Kas
    { id: 'acc_cash', name: 'Dompet Tunai', group: 'CASH', openingBalance: 500_000, active: true },
    { id: 'acc_petty', name: 'Kas Kecil', group: 'CASH', openingBalance: 200_000, active: false },
    // Bank
    { id: 'acc_bca', name: 'BCA', group: 'BANK', openingBalance: 14_500_000, active: true },
    { id: 'acc_mandiri', name: 'Mandiri', group: 'BANK', openingBalance: 0, active: false },
    { id: 'acc_bni', name: 'BNI', group: 'BANK', openingBalance: 0, active: false },
    { id: 'acc_bri', name: 'BRI', group: 'BANK', openingBalance: 0, active: false },
    { id: 'acc_bsi', name: 'BSI', group: 'BANK', openingBalance: 0, active: false },
    { id: 'acc_seabank', name: 'SeaBank', group: 'BANK', openingBalance: 12_500_000, active: true },
    { id: 'acc_jago', name: 'Bank Jago', group: 'BANK', openingBalance: 6_200_000, active: true },
    { id: 'acc_blu', name: 'blu', group: 'BANK', openingBalance: 0, active: false },
    { id: 'acc_jenius', name: 'Jenius', group: 'BANK', openingBalance: 0, active: false },
    { id: 'acc_cimb', name: 'CIMB Niaga', group: 'BANK', openingBalance: 0, active: false },
    // E-Wallet
    { id: 'acc_shopeepay', name: 'ShopeePay', group: 'EWALLET', openingBalance: 450_000, active: true },
    { id: 'acc_gopay', name: 'GoPay', group: 'EWALLET', openingBalance: 850_000, active: true },
    { id: 'acc_ovo', name: 'OVO', group: 'EWALLET', openingBalance: 0, active: false },
    { id: 'acc_dana', name: 'DANA', group: 'EWALLET', openingBalance: 300_000, active: true },
    { id: 'acc_linkaja', name: 'LinkAja', group: 'EWALLET', openingBalance: 0, active: false },
    // PayLater / Kartu Kredit
    { id: 'acc_spaylater', name: 'SPayLater', group: 'LIABILITY_CARD', openingBalance: 0, active: true },
    { id: 'acc_gopaylater', name: 'GoPay Later', group: 'LIABILITY_CARD', openingBalance: 0, active: false },
    { id: 'acc_kredivo', name: 'Kredivo', group: 'LIABILITY_CARD', openingBalance: 0, active: false },
    { id: 'acc_cc', name: 'Kartu Kredit', group: 'LIABILITY_CARD', openingBalance: 1_850_000, active: true },
    // RDN
    { id: 'acc_rdn_bibit', name: 'Bibit (RDN)', group: 'RDN', openingBalance: 1_500_000, active: true },
    { id: 'acc_rdn_pluang', name: 'Pluang (Kas)', group: 'RDN', openingBalance: 0, active: false },
    { id: 'acc_rdn_stockbit', name: 'Stockbit (RDN)', group: 'RDN', openingBalance: 750_000, active: true }
  ];

  const DEFAULT_CATEGORIES = [
    // Pemasukan - Aktif
    { id: 'cat_inc_gaji', name: 'Gaji', kind: 'INCOME', bucket: 'AKTIF' },
    { id: 'cat_inc_bonus', name: 'Bonus', kind: 'INCOME', bucket: 'AKTIF' },
    { id: 'cat_inc_freelance', name: 'Freelance', kind: 'INCOME', bucket: 'AKTIF' },
    { id: 'cat_inc_usaha', name: 'Hasil Usaha', kind: 'INCOME', bucket: 'AKTIF' },
    // Pemasukan - Pasif
    { id: 'cat_inc_dividen', name: 'Dividen & Kupon', kind: 'INCOME', bucket: 'PASIF' },
    { id: 'cat_inc_bunga', name: 'Bunga Bank / Deposito', kind: 'INCOME', bucket: 'PASIF' },
    { id: 'cat_inc_sewa', name: 'Pendapatan Sewa', kind: 'INCOME', bucket: 'PASIF' },
    { id: 'cat_inc_lain', name: 'Pemasukan Lainnya', kind: 'INCOME', bucket: 'PASIF' },
    // Pengeluaran - Tetap
    { id: 'cat_exp_kos', name: 'Kos / Kontrakan / KPR', kind: 'EXPENSE', bucket: 'TETAP' },
    { id: 'cat_exp_utilitas', name: 'Listrik, Air & Internet', kind: 'EXPENSE', bucket: 'TETAP' },
    { id: 'cat_exp_stnk', name: 'Pajak Tahunan (STNK)', kind: 'EXPENSE', bucket: 'TETAP' },
    { id: 'cat_exp_pbb', name: 'PBB / Pajak Properti', kind: 'EXPENSE', bucket: 'TETAP' },
    { id: 'cat_exp_premi', name: 'Premi Asuransi', kind: 'EXPENSE', bucket: 'TETAP' },
    { id: 'cat_exp_servis', name: 'Servis Berkala', kind: 'EXPENSE', bucket: 'TETAP' },
    { id: 'cat_exp_cicilan', name: 'Cicilan Wajib', kind: 'EXPENSE', bucket: 'TETAP' },
    { id: 'cat_exp_bunga', name: 'Bunga & Biaya Admin', kind: 'EXPENSE', bucket: 'TETAP' },
    // Pengeluaran - Variabel
    { id: 'cat_exp_makan', name: 'Makan & Minum', kind: 'EXPENSE', bucket: 'VARIABEL' },
    { id: 'cat_exp_transport', name: 'Transportasi & BBM', kind: 'EXPENSE', bucket: 'VARIABEL' },
    { id: 'cat_exp_belanja', name: 'Kebutuhan Rumah Tangga', kind: 'EXPENSE', bucket: 'VARIABEL' },
    { id: 'cat_exp_sehat', name: 'Kesehatan & Obat', kind: 'EXPENSE', bucket: 'VARIABEL' },
    // Pengeluaran - Diskresioner
    { id: 'cat_exp_hiburan', name: 'Hiburan & Langganan', kind: 'EXPENSE', bucket: 'DISKRESIONER' },
    { id: 'cat_exp_nongkrong', name: 'Kopi & Nongkrong', kind: 'EXPENSE', bucket: 'DISKRESIONER' },
    { id: 'cat_exp_hobi', name: 'Hobi & Belanja Gaya Hidup', kind: 'EXPENSE', bucket: 'DISKRESIONER' },
    { id: 'cat_exp_lain', name: 'Pengeluaran Lainnya', kind: 'EXPENSE', bucket: 'DISKRESIONER' }
  ];

  const INSTRUMENT_META = {
    REKSADANA: { label: 'RDPU / Reksa Dana', color: '#C6F865' },
    OBLIGASI: { label: 'Obligasi / SBN', color: '#60A5FA' },
    SAHAM: { label: 'Saham', color: '#C9CFFF' },
    DEPOSITO: { label: 'Deposito', color: '#34D399' },
    EMAS: { label: 'Emas', color: '#F5B841' },
    KRIPTO_LAINNYA: { label: 'Kripto & Lainnya', color: '#F06A5A' }
  };

  const TX_TYPE_META = {
    INCOME: { label: 'Pemasukan', short: 'Masuk' },
    EXPENSE: { label: 'Pengeluaran', short: 'Keluar' },
    TRANSFER: { label: 'Mutasi / Transfer', short: 'Mutasi' },
    GOAL_DEPOSIT: { label: 'Tabung / Setor Target', short: 'Setor Target' },
    GOAL_WITHDRAW: { label: 'Tarik Tabungan', short: 'Tarik Target' },
    INVEST_TRADE: { label: 'Beli / Jual Investasi', short: 'Investasi' },
    DEBT_PAYMENT: { label: 'Bayar Utang / Cicilan', short: 'Bayar Utang' },
    LOAN_DISBURSEMENT: { label: 'Pencairan Pinjaman / Utang', short: 'Pinjaman' },
    RECEIVABLE: { label: 'Talangan / Piutang', short: 'Piutang' }
  };

  const ACCENT_PRESETS = [
    { id: 'lime', label: 'Lime', hex: '#C6F865' },
    { id: 'emerald', label: 'Emerald', hex: '#34D399' },
    { id: 'blue', label: 'Electric Blue', hex: '#3B82F6' },
    { id: 'lavender', label: 'Lavender', hex: '#A78BFA' },
    { id: 'amber', label: 'Amber', hex: '#F59E0B' },
    { id: 'coral', label: 'Coral', hex: '#F06A5A' }
  ];

  // Runtime privacy flag
  let privacyMode = false;

  function loadThemePrefs() {
    const defaults = {
      mode: 'dark', // dark | amoled | light | system
      accentHex: '#C6F865',
      density: 'comfortable', // comfortable | compact
      radius: 'round', // round | sharp
      privacy: false
    };
    try {
      const raw = localStorage.getItem(THEME_KEY);
      if (raw) {
        const p = JSON.parse(raw);
        return { ...defaults, ...p };
      }
    } catch (_) {}
    return defaults;
  }

  let themePrefs = loadThemePrefs();
  privacyMode = !!themePrefs.privacy;

  function saveThemePrefs(next) {
    themePrefs = { ...themePrefs, ...next };
    privacyMode = !!themePrefs.privacy;
    try {
      localStorage.setItem(THEME_KEY, JSON.stringify(themePrefs));
    } catch (_) {}
  }

  function hexToRgb(hex) {
    const clean = String(hex || '#C6F865').replace('#', '');
    const full = clean.length === 3 ? clean.split('').map((c) => c + c).join('') : clean;
    const num = parseInt(full, 16);
    if (!Number.isFinite(num)) return { r: 198, g: 248, b: 101 };
    return { r: (num >> 16) & 255, g: (num >> 8) & 255, b: num & 255 };
  }

  function contrastInk(hex) {
    const { r, g, b } = hexToRgb(hex);
    const yiq = (r * 299 + g * 587 + b * 114) / 1000;
    return yiq >= 150 ? '#09090B' : '#FFFFFF';
  }

  function esc(str) {
    return String(str ?? '')
      .replace(/&/g, '&amp;')
      .replace(/</g, '&lt;')
      .replace(/>/g, '&gt;')
      .replace(/"/g, '&quot;')
      .replace(/'/g, '&#39;');
  }

  function uid(prefix = 'id') {
    return `${prefix}_${Date.now().toString(36)}_${Math.random().toString(36).slice(2, 7)}`;
  }

  function jakartaTodayIso() {
    return new Intl.DateTimeFormat('en-CA', {
      timeZone: 'Asia/Jakarta',
      year: 'numeric',
      month: '2-digit',
      day: '2-digit'
    }).format(new Date());
  }

  function currentMonthKey() {
    return jakartaTodayIso().slice(0, 7);
  }

  function daysInMonth(ym) {
    const [y, m] = ym.split('-').map(Number);
    return new Date(Date.UTC(y, m, 0)).getUTCDate();
  }

  function shiftMonth(ym, delta) {
    const [y, m] = ym.split('-').map(Number);
    const d = new Date(Date.UTC(y, m - 1 + delta, 1));
    return `${d.getUTCFullYear()}-${String(d.getUTCMonth() + 1).padStart(2, '0')}`;
  }

  function clampDay(ym, d) {
    const maxD = daysInMonth(ym);
    return `${ym}-${String(Math.min(Math.max(1, d), maxD)).padStart(2, '0')}`;
  }

  function formatMonthFull(ym) {
    const [y, m] = ym.split('-').map(Number);
    return `${MONTHS_FULL_ID[(m || 1) - 1]} ${y}`;
  }

  function formatMonthShort(ym) {
    const m = Number(ym.split('-')[1] || 1);
    return MONTHS_ID[(m || 1) - 1];
  }

  function formatDateId(iso) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(iso || '')) return String(iso || '');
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

  function formatDateShortId(iso) {
    if (!/^\d{4}-\d{2}-\d{2}$/.test(iso || '')) return String(iso || '');
    const [y, m, d] = iso.split('-').map(Number);
    const dt = new Date(Date.UTC(y, m - 1, d));
    return new Intl.DateTimeFormat('id-ID', {
      day: 'numeric',
      month: 'short',
      year: 'numeric',
      timeZone: 'UTC'
    }).format(dt);
  }

  function formatRpRaw(val) {
    const n = Math.round(Number(val) || 0);
    const sign = n < 0 ? '-' : '';
    return `${sign}Rp${Math.abs(n).toLocaleString('id-ID')}`;
  }

  function formatRp(val) {
    if (privacyMode) return 'Rp••••••';
    return formatRpRaw(val);
  }

  function formatRpCompact(val) {
    if (privacyMode) return 'Rp•••';
    const n = Math.round(Number(val) || 0);
    const sign = n < 0 ? '-' : '';
    const abs = Math.abs(n);
    if (abs >= 1_000_000_000) return `${sign}Rp${(abs / 1_000_000_000).toLocaleString('id-ID', { maximumFractionDigits: 1 })} M`;
    if (abs >= 1_000_000) return `${sign}Rp${(abs / 1_000_000).toLocaleString('id-ID', { maximumFractionDigits: 1 })} jt`;
    if (abs >= 1_000) return `${sign}Rp${(abs / 1_000).toLocaleString('id-ID', { maximumFractionDigits: 0 })} rb`;
    return `${sign}Rp${abs}`;
  }

  function formatPct(num) {
    if (!Number.isFinite(num)) return '— (N/A)';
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

  function parseDecimal(raw) {
    const s = String(raw ?? '').trim().replace(/\s+/g, '').replace(',', '.');
    const v = parseFloat(s);
    return Number.isFinite(v) ? v : 0;
  }

  // Largest-remainder rounding so sub-category % ALWAYS equals parent % (in 0.1% units)
  function largestRemainderPercents(values, targetPct) {
    const totalVal = values.reduce((s, v) => s + Math.max(0, v), 0);
    if (totalVal <= 0 || !Number.isFinite(targetPct) || targetPct <= 0) {
      return values.map(() => 0);
    }
    const targetUnits = Math.round(targetPct * 10); // tenths of a percent
    const exact = values.map((v) => (Math.max(0, v) / totalVal) * targetUnits);
    const floors = exact.map((e) => Math.floor(e));
    let remainder = targetUnits - floors.reduce((s, f) => s + f, 0);
    const order = exact
      .map((e, i) => ({ i, frac: e - Math.floor(e) }))
      .sort((a, b) => b.frac - a.frac);
    for (let k = 0; k < order.length && remainder > 0; k++) {
      floors[order[k].i] += 1;
      remainder -= 1;
    }
    return floors.map((f) => f / 10);
  }

  function daysUntilIso(dateIso) {
    const today = jakartaTodayIso();
    const [ty, tm, td] = today.split('-').map(Number);
    const [dy, dm, dd] = String(dateIso || today).split('-').map(Number);
    const tMs = Date.UTC(ty, tm - 1, td);
    const dMs = Date.UTC(dy, dm - 1, dd);
    return Math.round((dMs - tMs) / 86_400_000);
  }

  function buildDemoState() {
    const cm = currentMonthKey();
    const today = jakartaTodayIso();
    const dayOfMonth = Number(today.slice(8, 10));
    const accounts = PRESET_ACCOUNTS.map((a) => ({ ...a }));
    const categories = DEFAULT_CATEGORIES.map((c) => ({ ...c }));

    const debts = [
      { id: 'debt_motor', name: 'Cicilan Motor', balance: 10_450_000, monthlyDue: 950_000, interestRate: 11.5 }
    ];

    const goals = [
      {
        id: 'goal_darurat',
        name: 'Dana Darurat (Lajang 6×)',
        kind: 'EMERGENCY',
        storageAccountId: 'acc_seabank',
        target: 36_000_000,
        saved: 10_500_000,
        status: 'ACTIVE',
        profile: 'SINGLE',
        monthsMultiplier: 6
      },
      {
        id: 'goal_laptop',
        name: 'Upgrade Laptop Kerja',
        kind: 'SINKING_TARGET',
        storageAccountId: 'acc_jago',
        target: 14_000_000,
        saved: 4_200_000,
        status: 'ACTIVE'
      },
      {
        id: 'goal_piutang_raka',
        name: 'Talangan Tiket Raka',
        kind: 'OTHER_RECEIVABLE',
        storageAccountId: 'acc_bca',
        target: 1_250_000,
        saved: 1_250_000,
        status: 'ACTIVE'
      }
    ];

    const investments = [
      {
        id: 'inv_rdpu',
        instrument: 'REKSADANA',
        subType: 'Pasar Uang',
        name: 'Sucorinvest Money Market Fund',
        platform: 'Bibit',
        units: 14200,
        avgBuyPrice: 1850,
        currentPrice: 1965,
        annualYieldPct: 5.1,
        currency: 'IDR',
        fxRate: 1,
        targetWeightPct: 30
      },
      {
        id: 'inv_sbn',
        instrument: 'OBLIGASI',
        subType: 'ORI',
        name: 'ORI027-T3',
        platform: 'Bibit',
        principal: 15_000_000,
        couponRatePct: 6.65,
        couponFreq: 12,
        maturityDate: `${Number(cm.slice(0, 4)) + 2}-02-15`,
        taxEnabled: true,
        targetWeightPct: 25
      },
      {
        id: 'inv_bbca',
        instrument: 'SAHAM',
        subType: 'BEI (Lot)',
        name: 'Bank Central Asia',
        ticker: 'BBCA',
        platform: 'Stockbit',
        qty: 10, // lots (x100 shares)
        isLot: true,
        avgBuyPrice: 9250,
        currentPrice: 10150,
        annualDividendPerShare: 270,
        currency: 'IDR',
        fxRate: 1,
        targetWeightPct: 25
      },
      {
        id: 'inv_dep',
        instrument: 'DEPOSITO',
        subType: 'Deposito',
        name: 'Deposito SeaBank 3 Bulan',
        platform: 'SeaBank',
        principal: 10_000_000,
        ratePct: 6.0,
        tenorMonths: 3,
        maturityDate: clampDay(shiftMonth(cm, 2), 18),
        taxEnabled: true,
        targetWeightPct: 10
      },
      {
        id: 'inv_emas',
        instrument: 'EMAS',
        subType: 'Logam Mulia',
        name: 'Emas Antam Digital',
        platform: 'Pluang',
        grams: 6.5,
        buyPricePerGram: 1_240_000,
        buybackPricePerGram: 1_435_000,
        targetWeightPct: 10
      }
    ];

    const recurringRules = [
      {
        id: 'rec_gaji',
        title: 'Gaji Bulanan',
        type: 'INCOME',
        categoryId: 'cat_inc_gaji',
        amount: 12_500_000,
        accountId: 'acc_bca',
        dayOfMonth: 1,
        endMonth: '',
        active: true
      },
      {
        id: 'rec_kos',
        title: 'Kos & Listrik',
        type: 'EXPENSE',
        categoryId: 'cat_exp_kos',
        amount: 1_850_000,
        accountId: 'acc_bca',
        dayOfMonth: 3,
        endMonth: '',
        active: true
      },
      {
        id: 'rec_internet',
        title: 'Internet Rumah',
        type: 'EXPENSE',
        categoryId: 'cat_exp_utilitas',
        amount: 385_000,
        accountId: 'acc_bca',
        dayOfMonth: 5,
        endMonth: '',
        active: true
      }
    ];

    const nextStnk = clampDay(shiftMonth(cm, 0), Math.min(28, dayOfMonth + 6));
    const nextServis = clampDay(shiftMonth(cm, 1), 12);
    const nextPremi = clampDay(shiftMonth(cm, 4), 20);
    const annualBills = [
      {
        id: 'ann_stnk',
        name: 'Pajak Tahunan (STNK) Motor',
        categoryId: 'cat_exp_stnk',
        annualAmount: 480_000,
        dueDate: nextStnk,
        accountId: 'acc_bca',
        notes: 'Pisah dari premi asuransi'
      },
      {
        id: 'ann_servis',
        name: 'Servis Berkala & Ganti Oli',
        categoryId: 'cat_exp_servis',
        annualAmount: 1_200_000,
        dueDate: nextServis,
        accountId: 'acc_jago',
        notes: 'Estimasi 1 tahun'
      },
      {
        id: 'ann_premi',
        name: 'Premi Asuransi Kesehatan',
        categoryId: 'cat_exp_premi',
        annualAmount: 3_600_000,
        dueDate: nextPremi,
        accountId: 'acc_bca',
        notes: 'Polis tahunan'
      }
    ];

    const fixedAssets = [
      { id: 'fa_motor', name: 'Sepeda Motor Harian', value: 18_500_000, acquiredDate: `${Number(cm.slice(0, 4)) - 1}-05-10` }
    ];

    const txs = [];
    for (let i = 5; i >= 0; i--) {
      const ym = shiftMonth(cm, -i);
      const isCurr = i === 0;
      const pushIfPast = (day, tx) => {
        if (!isCurr || day <= dayOfMonth) {
          txs.push({ id: uid('tx'), date: clampDay(ym, day), ...tx });
        }
      };

      pushIfPast(1, {
        type: 'INCOME',
        amount: 12_500_000,
        categoryId: 'cat_inc_gaji',
        category: 'Gaji',
        note: `Gaji Bulanan ${formatMonthShort(ym)}`,
        accountId: 'acc_bca',
        toAccountId: null,
        recurringKey: isCurr ? `rec_gaji::${ym}` : null
      });
      if (i % 2 === 0) {
        pushIfPast(11, {
          type: 'INCOME',
          amount: 2_100_000 + i * 100_000,
          categoryId: 'cat_inc_freelance',
          category: 'Freelance',
          note: 'Proyek Desain & Audit',
          accountId: 'acc_jago',
          toAccountId: null
        });
      }
      pushIfPast(3, {
        type: 'EXPENSE',
        amount: 1_850_000,
        categoryId: 'cat_exp_kos',
        category: 'Kos / Kontrakan / KPR',
        note: 'Kos & Listrik',
        accountId: 'acc_bca',
        toAccountId: null,
        recurringKey: isCurr ? `rec_kos::${ym}` : null
      });
      pushIfPast(5, {
        type: 'EXPENSE',
        amount: 385_000,
        categoryId: 'cat_exp_utilitas',
        category: 'Listrik, Air & Internet',
        note: 'Internet Rumah',
        accountId: 'acc_bca',
        toAccountId: null,
        recurringKey: isCurr ? `rec_internet::${ym}` : null
      });
      pushIfPast(6, {
        type: 'DEBT_PAYMENT',
        amount: 950_000,
        principalAmount: 820_000,
        feeAmount: 130_000,
        debtId: 'debt_motor',
        categoryId: 'cat_exp_cicilan',
        category: 'Cicilan Wajib',
        note: 'Angsuran Motor Bulanan',
        accountId: 'acc_bca',
        toAccountId: null
      });
      pushIfPast(7, {
        type: 'EXPENSE',
        amount: 640_000 + i * 30_000,
        categoryId: 'cat_exp_makan',
        category: 'Makan & Minum',
        note: 'Belanja Dapur & Makan Siang',
        accountId: 'acc_gopay',
        toAccountId: null
      });
      pushIfPast(10, {
        type: 'EXPENSE',
        amount: 420_000,
        categoryId: 'cat_exp_transport',
        category: 'Transportasi & BBM',
        note: 'BBM & Commuter Line',
        accountId: 'acc_shopeepay',
        toAccountId: null
      });
      pushIfPast(14, {
        type: 'EXPENSE',
        amount: 760_000,
        categoryId: 'cat_exp_belanja',
        category: 'Kebutuhan Rumah Tangga',
        note: 'Belanja Bulanan Minimarket',
        accountId: 'acc_jago',
        toAccountId: null
      });
      pushIfPast(17, {
        type: 'EXPENSE',
        amount: 295_000,
        categoryId: 'cat_exp_hiburan',
        category: 'Hiburan & Langganan',
        note: 'Streaming & Bioskop',
        accountId: 'acc_cc',
        toAccountId: null
      });
      pushIfPast(2, {
        type: 'TRANSFER',
        amount: 2_000_000,
        categoryId: null,
        category: 'Mutasi / Transfer',
        note: 'Isi Saldo RDN Bibit',
        accountId: 'acc_bca',
        toAccountId: 'acc_rdn_bibit'
      });
    }

    return {
      schemaVersion: 4,
      isDemo: true,
      accounts,
      categories,
      debts,
      goals,
      investments,
      fixedAssets,
      recurringRules,
      dismissedPeriods: [],
      annualBills,
      budgetConfig: {
        basis: 'CURRENT_INCOME', // CURRENT_INCOME | FIXED_TARGET
        fixedTargetIncome: 12_500_000,
        preset: '40_30_20_10', // 50_30_20 | 40_30_20_10 | CUSTOM
        unit: 'PCT', // PCT | RP
        allocations: {
          TETAP: 40,
          VARIABEL: 20,
          DISKRESIONER: 10,
          TABUNGAN: 20,
          CADANGAN: 10
        }
      },
      usdToIdrRate: 16200,
      transactions: txs.sort((a, b) => b.date.localeCompare(a.date))
    };
  }

  function buildEmptyState() {
    return {
      schemaVersion: 4,
      isDemo: false,
      accounts: PRESET_ACCOUNTS.map((a) => ({ ...a, openingBalance: 0 })),
      categories: DEFAULT_CATEGORIES.map((c) => ({ ...c })),
      debts: [],
      goals: [],
      investments: [],
      fixedAssets: [],
      recurringRules: [],
      dismissedPeriods: [],
      annualBills: [],
      budgetConfig: {
        basis: 'CURRENT_INCOME',
        fixedTargetIncome: 10_000_000,
        preset: '50_30_20',
        unit: 'PCT',
        allocations: {
          TETAP: 50,
          VARIABEL: 18,
          DISKRESIONER: 12,
          TABUNGAN: 15,
          CADANGAN: 5
        }
      },
      usdToIdrRate: 16200,
      transactions: []
    };
  }

  // Safe non-destructive migration preserving ALL existing user data
  function migrateState(raw) {
    if (!raw || typeof raw !== 'object') return buildDemoState();
    const base = buildEmptyState();

    // Migrate accounts (support old `kind`: 'KAS'/'INVESTASI')
    const rawAccs = Array.isArray(raw.accounts) ? raw.accounts : [];
    const accMap = new Map();
    base.accounts.forEach((a) => accMap.set(a.id, { ...a }));
    rawAccs.forEach((a) => {
      if (!a || !a.id) return;
      let group = a.group;
      if (!group) {
        if (a.kind === 'INVESTASI') group = 'RDN';
        else if (/paylater|kredivo|kartu kredit|cc/i.test(a.name || '')) group = 'LIABILITY_CARD';
        else if (/gopay|ovo|dana|shopee|linkaja/i.test(a.name || '')) group = 'EWALLET';
        else if (/tunai|dompet|kas/i.test(a.name || '')) group = 'CASH';
        else group = 'BANK';
      }
      accMap.set(a.id, {
        id: a.id,
        name: String(a.name || 'Akun'),
        group,
        openingBalance: Math.round(Number(a.openingBalance) || 0),
        active: a.active !== undefined ? !!a.active : true
      });
    });

    // Migrate categories
    const catMap = new Map();
    DEFAULT_CATEGORIES.forEach((c) => catMap.set(c.id, { ...c }));
    (Array.isArray(raw.categories) ? raw.categories : []).forEach((c) => {
      if (c && c.id && c.name) catMap.set(c.id, { ...c });
    });

    const catByName = {};
    catMap.forEach((c) => { catByName[c.name.toLowerCase()] = c; });

    // Migrate goals
    const goals = (Array.isArray(raw.goals) ? raw.goals : []).map((g) => ({
      id: g.id || uid('goal'),
      name: String(g.name || 'Target'),
      kind: g.kind || (/darurat/i.test(g.name || '') ? 'EMERGENCY' : 'SINKING_TARGET'),
      storageAccountId: g.storageAccountId || 'acc_bca',
      target: Math.max(0, Math.round(Number(g.target) || 0)),
      saved: Math.max(0, Math.round(Number(g.saved) || 0)),
      status: g.status || 'ACTIVE',
      ...(g.realizeMode ? { realizeMode: g.realizeMode } : {}),
      profile: g.profile || 'SINGLE',
      monthsMultiplier: Number(g.monthsMultiplier) || 6
    }));

    // Migrate transactions & rename "Premi STNK" -> "Pajak Tahunan (STNK)"
    const transactions = (Array.isArray(raw.transactions) ? raw.transactions : []).map((t) => {
      let category = String(t.category || '');
      if (/premi\s*stnk/i.test(category)) category = 'Pajak Tahunan (STNK)';
      let categoryId = t.categoryId || null;
      if (!categoryId && category) {
        const match = catByName[category.toLowerCase()];
        if (match) categoryId = match.id;
      }
      const type = TX_TYPE_META[t.type || t.txType] ? (t.type || t.txType) : 'EXPENSE';
      return {
        ...t,
        id: t.id || uid('tx'),
        date: /^\d{4}-\d{2}-\d{2}$/.test(t.date || '') ? t.date : jakartaTodayIso(),
        type,
        amount: Math.max(0, Math.round(Number(t.amount) || 0)),
        categoryId,
        category: category || (catMap.get(categoryId)?.name || TX_TYPE_META[type].short),
        note: String(t.note || '').replace(/premi\s*stnk/gi, 'Pajak Tahunan (STNK)'),
        accountId: t.accountId || '',
        toAccountId: t.toAccountId || null
      };
    });

    return {
      schemaVersion: 4,
      isDemo: !!raw.isDemo,
      accounts: Array.from(accMap.values()),
      categories: Array.from(catMap.values()),
      debts: Array.isArray(raw.debts) ? raw.debts.map((d) => ({
        id: d.id || uid('debt'),
        name: String(d.name || 'Utang'),
        balance: Math.max(0, Math.round(Number(d.balance) || 0)),
        monthlyDue: Math.max(0, Math.round(Number(d.monthlyDue) || 0)),
        interestRate: Number(d.interestRate) || 0
      })) : [],
      goals,
      investments: Array.isArray(raw.investments) ? raw.investments : [],
      fixedAssets: Array.isArray(raw.fixedAssets) ? raw.fixedAssets : [],
      recurringRules: Array.isArray(raw.recurringRules) ? raw.recurringRules : [],
      dismissedPeriods: Array.isArray(raw.dismissedPeriods) ? raw.dismissedPeriods : [],
      annualBills: Array.isArray(raw.annualBills) ? raw.annualBills.map((b) => ({
        ...b,
        name: String(b.name || '').replace(/premi\s*stnk/gi, 'Pajak Tahunan (STNK)')
      })) : [],
      budgetConfig: raw.budgetConfig ? { ...base.budgetConfig, ...raw.budgetConfig } : base.budgetConfig,
      usdToIdrRate: Number(raw.usdToIdrRate) > 0 ? Number(raw.usdToIdrRate) : 16200,
      transactions: transactions.sort((a, b) => b.date.localeCompare(a.date))
    };
  }

  let state = null;

  function loadState() {
    try {
      const raw = localStorage.getItem(STORAGE_KEY);
      if (raw) {
        const parsed = JSON.parse(raw);
        if (parsed && Array.isArray(parsed.accounts) && Array.isArray(parsed.transactions)) {
          const migrated = migrateState(parsed);
          localStorage.setItem(STORAGE_KEY, JSON.stringify(migrated));
          return migrated;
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
  }

  state = loadState();

  function getAccount(id) {
    return state.accounts.find((a) => a.id === id) || null;
  }

  function getCategory(id) {
    return state.categories.find((c) => c.id === id) || null;
  }

  function getCategoryBucket(tx) {
    if (tx.type === 'DEBT_PAYMENT') return 'TETAP';
    const cat = tx.categoryId ? getCategory(tx.categoryId) : null;
    if (cat) return cat.bucket;
    if (tx.type === 'INCOME') return 'AKTIF';
    const lower = String(tx.category || '').toLowerCase();
    if (/(kos|kontrak|kpr|listrik|air|internet|utilitas|stnk|pbb|asuransi|premi|servis|cicil|bunga|admin)/.test(lower)) return 'TETAP';
    if (/(makan|minum|transport|bbm|rumah tangga|sehat|obat|apotek)/.test(lower)) return 'VARIABEL';
    return 'DISKRESIONER';
  }

  // Delta applied by a transaction to an account balance (positive = increases asset balance OR increases liability owed)
  function txEffectOnAccount(tx, acc) {
    const isLiab = acc.group === 'LIABILITY_CARD';
    const amt = Math.round(Number(tx.amount) || 0);
    if (tx.type === 'INCOME' && tx.accountId === acc.id) return isLiab ? -amt : amt;
    if (tx.type === 'EXPENSE' && tx.accountId === acc.id) return isLiab ? amt : -amt;
    if (tx.type === 'TRANSFER') {
      let d = 0;
      if (tx.accountId === acc.id) d += isLiab ? amt : -amt;
      if (tx.toAccountId === acc.id) d += isLiab ? -amt : amt;
      return d;
    }
    if (tx.type === 'GOAL_DEPOSIT') {
      const goal = state.goals.find((g) => g.id === tx.goalId);
      const storageId = goal?.storageAccountId || tx.accountId;
      if (storageId === tx.accountId) {
        // Stayed in same account (just earmarked) — except if paid with PayLater
        if (isLiab && tx.accountId === acc.id) return amt;
        return 0;
      }
      let d = 0;
      if (tx.accountId === acc.id) d += isLiab ? amt : -amt;
      if (storageId === acc.id) d += isLiab ? -amt : amt;
      return d;
    }
    if (tx.type === 'GOAL_WITHDRAW') {
      const goal = state.goals.find((g) => g.id === tx.goalId);
      const storageId = goal?.storageAccountId || tx.accountId || tx.toAccountId;
      if (tx.isCapitalizeOutflow || tx.isConsumeOutflow || !tx.toAccountId) {
        if (storageId === acc.id) return isLiab ? amt : -amt;
        return 0;
      }
      if (storageId === tx.toAccountId) return 0;
      let d = 0;
      if (storageId === acc.id) d += isLiab ? amt : -amt;
      if (tx.toAccountId === acc.id) d += isLiab ? -amt : amt;
      return d;
    }
    if (tx.type === 'INVEST_TRADE' && tx.accountId === acc.id) {
      return tx.tradeDirection === 'SELL' ? (isLiab ? -amt : amt) : (isLiab ? amt : -amt);
    }
    if (tx.type === 'DEBT_PAYMENT') {
      let d = 0;
      const totalOut = Math.round(Number(tx.principalAmount || tx.amount) + Number(tx.feeAmount || 0));
      if (tx.accountId === acc.id) d += isLiab ? totalOut : -totalOut;
      if (tx.toAccountId === acc.id) d += isLiab ? -Math.round(Number(tx.principalAmount || tx.amount)) : Math.round(Number(tx.principalAmount || tx.amount));
      return d;
    }
    if (tx.type === 'LOAN_DISBURSEMENT' && tx.accountId === acc.id) {
      return isLiab ? -amt : amt;
    }
    if (tx.type === 'RECEIVABLE' && tx.accountId === acc.id) {
      return tx.receivableDirection === 'COLLECT' ? (isLiab ? -amt : amt) : (isLiab ? amt : -amt);
    }
    return 0;
  }

  function computeAccountBalance(acc) {
    let bal = Math.round(Number(acc.openingBalance) || 0);
    for (const tx of state.transactions) {
      bal += txEffectOnAccount(tx, acc);
    }
    return bal;
  }

  function getAccountLedger(accId) {
    const acc = getAccount(accId);
    if (!acc) return { account: null, rows: [], endingBalance: 0 };
    const asc = [...state.transactions].sort((a, b) => a.date.localeCompare(b.date) || a.id.localeCompare(b.id));
    let running = Math.round(Number(acc.openingBalance) || 0);
    const rows = [];
    for (const tx of asc) {
      const delta = txEffectOnAccount(tx, acc);
      if (delta === 0) continue;
      running += delta;
      rows.push({ tx, delta, runningBalance: running });
    }
    return { account: acc, rows: rows.reverse(), endingBalance: running };
  }

  function getAllocatedForAccount(accId) {
    return state.goals
      .filter((g) => g.status === 'ACTIVE' && g.kind !== 'OTHER_RECEIVABLE' && g.storageAccountId === accId)
      .reduce((s, g) => s + Math.round(Number(g.saved) || 0), 0);
  }

  // Portfolio valuation (strictly separate from RDN cash!)
  function computeInvestmentValuation(inv) {
    const fx = inv.currency === 'USD' ? (Number(inv.fxRate) || state.usdToIdrRate || 16200) : 1;
    let cost = 0;
    let market = 0;
    let annualPassive = 0;

    if (inv.instrument === 'REKSADANA') {
      const units = Number(inv.units) || 0;
      cost = units * (Number(inv.avgBuyPrice) || 0) * fx;
      market = units * (Number(inv.currentPrice) || 0) * fx;
      annualPassive = market * ((Number(inv.annualYieldPct) || 0) / 100);
    } else if (inv.instrument === 'OBLIGASI') {
      const p = Number(inv.principal) || 0;
      cost = p * fx;
      market = p * fx;
      const gross = market * ((Number(inv.couponRatePct) || 0) / 100);
      annualPassive = inv.taxEnabled ? gross * 0.90 : gross;
    } else if (inv.instrument === 'SAHAM') {
      const shares = inv.isLot ? (Number(inv.qty) || 0) * 100 : (Number(inv.qty) || 0);
      cost = shares * (Number(inv.avgBuyPrice) || 0) * fx;
      market = shares * (Number(inv.currentPrice) || 0) * fx;
      annualPassive = shares * (Number(inv.annualDividendPerShare) || 0) * fx;
    } else if (inv.instrument === 'DEPOSITO') {
      const p = Number(inv.principal) || 0;
      cost = p;
      market = p;
      const gross = p * ((Number(inv.ratePct) || 0) / 100);
      annualPassive = inv.taxEnabled ? gross * 0.80 : gross;
    } else if (inv.instrument === 'EMAS') {
      const gr = Number(inv.grams) || 0;
      cost = gr * (Number(inv.buyPricePerGram) || 0);
      market = gr * (Number(inv.buybackPricePerGram) || 0);
      annualPassive = 0;
    } else {
      cost = (Number(inv.costBasis) || 0) * fx;
      market = (Number(inv.marketValue) || 0) * fx;
      annualPassive = Number(inv.annualYieldPct) ? market * (Number(inv.annualYieldPct) / 100) : 0;
    }

    const gain = Math.round(market - cost);
    const gainPct = cost > 0 ? ((market - cost) / cost) * 100 : NaN;
    return {
      cost: Math.round(cost),
      market: Math.round(market),
      gain,
      gainPct,
      annualPassive: Math.round(annualPassive)
    };
  }

  function getPortfolioSummary() {
    let totalCost = 0;
    let totalMarket = 0;
    let totalPassiveAnnual = 0;
    const byClass = {};
    Object.keys(INSTRUMENT_META).forEach((k) => { byClass[k] = 0; });

    const rows = state.investments.map((inv) => {
      const val = computeInvestmentValuation(inv);
      totalCost += val.cost;
      totalMarket += val.market;
      totalPassiveAnnual += val.annualPassive;
      const k = INSTRUMENT_META[inv.instrument] ? inv.instrument : 'KRIPTO_LAINNYA';
      byClass[k] += val.market;
      return { ...inv, ...val };
    });

    const gain = totalMarket - totalCost;
    const gainPct = totalCost > 0 ? (gain / totalCost) * 100 : NaN;
    return { rows, totalCost, totalMarket, gain, gainPct, totalPassiveAnnual, byClass };
  }

  function getNetWorthData() {
    let cash = 0;
    let bank = 0;
    let ewallet = 0;
    let rdn = 0;
    let cardDebt = 0;
    const accountRows = state.accounts.map((a) => {
      const bal = computeAccountBalance(a);
      const allocated = a.group === 'LIABILITY_CARD' ? 0 : getAllocatedForAccount(a.id);
      const free = a.group === 'LIABILITY_CARD' ? bal : bal - allocated;
      if (a.group === 'CASH') cash += bal;
      else if (a.group === 'BANK') bank += bal;
      else if (a.group === 'EWALLET') ewallet += bal;
      else if (a.group === 'RDN') rdn += bal;
      else if (a.group === 'LIABILITY_CARD') cardDebt += Math.max(0, bal);
      return { ...a, balance: bal, allocated, free };
    });

    const portfolio = getPortfolioSummary();
    const fixedAssetsTotal = state.fixedAssets.reduce((s, f) => s + Math.round(Number(f.value) || 0), 0);
    const receivablesTotal = state.goals
      .filter((g) => g.status === 'ACTIVE' && g.kind === 'OTHER_RECEIVABLE')
      .reduce((s, g) => s + Math.round(Number(g.saved) || 0), 0);
    const allocatedSavingsTotal = state.goals
      .filter((g) => g.status === 'ACTIVE' && g.kind !== 'OTHER_RECEIVABLE')
      .reduce((s, g) => s + Math.round(Number(g.saved) || 0), 0);
    const liquidAssets = cash + bank + ewallet;
    const totalAssets = liquidAssets + rdn + portfolio.totalMarket + fixedAssetsTotal + receivablesTotal;
    const loanDebt = state.debts.reduce((s, d) => s + Math.round(Number(d.balance) || 0), 0);
    const totalDebts = loanDebt + cardDebt;
    const netWorth = totalAssets - totalDebts;
    const negativeLiquidAccounts = accountRows.filter((a) => ['CASH', 'BANK', 'EWALLET'].includes(a.group) && a.balance < 0);

    return {
      cash, bank, ewallet, liquidAssets, rdn,
      portfolioMarket: portfolio.totalMarket,
      fixedAssetsTotal, receivablesTotal, allocatedSavingsTotal,
      totalAssets, loanDebt, cardDebt, totalDebts, netWorth,
      accountRows, negativeLiquidAccounts
    };
  }

  function getMonthlyAnnualReserve() {
    return state.annualBills.reduce((s, b) => s + Math.round((Number(b.annualAmount) || 0) / 12), 0);
  }

  function getMandatoryMonthlyDebtDue() {
    const loans = state.debts.reduce((s, d) => s + Math.round(Number(d.monthlyDue) || 0), 0);
    return loans;
  }

  function getSummaryForMonth(ym) {
    let income = 0;
    let expense = 0;
    const incomeByBucket = { AKTIF: 0, PASIF: 0 };
    const expenseByBucket = { TETAP: 0, VARIABEL: 0, DISKRESIONER: 0 };
    const expenseByCat = {};
    const incomeByCat = {};
    const txs = state.transactions.filter((t) => t.date.startsWith(ym));
    let goalDeposits = 0;
    let investBuys = 0;
    let loanInflow = 0;
    let debtPrincipalPaid = 0;
    let goalWithdrawals = 0;

    for (const t of txs) {
      if (t.type === 'INCOME') {
        income += t.amount;
        const b = getCategoryBucket(t) === 'PASIF' ? 'PASIF' : 'AKTIF';
        incomeByBucket[b] += t.amount;
        incomeByCat[t.category || 'Lainnya'] = (incomeByCat[t.category || 'Lainnya'] || 0) + t.amount;
      } else if (t.type === 'EXPENSE') {
        expense += t.amount;
        const b = ['TETAP', 'VARIABEL', 'DISKRESIONER'].includes(getCategoryBucket(t)) ? getCategoryBucket(t) : 'DISKRESIONER';
        expenseByBucket[b] += t.amount;
        expenseByCat[t.category || 'Lainnya'] = (expenseByCat[t.category || 'Lainnya'] || 0) + t.amount;
      } else if (t.type === 'DEBT_PAYMENT') {
        // Principal reduces debt balance (not double-counted as expense); only interest/fee is expense!
        const fee = Math.round(Number(t.feeAmount) || 0);
        const princ = Math.round(Number(t.principalAmount ?? t.amount) || 0);
        debtPrincipalPaid += princ;
        if (fee > 0) {
          expense += fee;
          expenseByBucket.TETAP += fee;
          expenseByCat['Bunga & Biaya Admin'] = (expenseByCat['Bunga & Biaya Admin'] || 0) + fee;
        }
      } else if (t.type === 'LOAN_DISBURSEMENT') {
        // Financing inflow increases cash + debt, NOT income!
        loanInflow += t.amount;
      } else if (t.type === 'GOAL_DEPOSIT') {
        goalDeposits += t.amount;
      } else if (t.type === 'GOAL_WITHDRAW') {
        if (t.isConsumeOutflow) {
          // Realized consumption target (not an asset) counts as expense
          expense += t.amount;
          expenseByBucket.DISKRESIONER += t.amount;
          const lbl = t.category || 'Konsumsi Target';
          expenseByCat[lbl] = (expenseByCat[lbl] || 0) + t.amount;
        } else {
          goalWithdrawals += t.amount;
        }
      } else if (t.type === 'INVEST_TRADE' && t.tradeDirection !== 'SELL') {
        investBuys += t.amount;
      }
    }

    const surplus = income - expense;
    const savingsRate = income > 0 ? (surplus / income) * 100 : NaN;
    return {
      income, expense, surplus, savingsRate,
      incomeByBucket, expenseByBucket,
      expenseByCat, incomeByCat,
      goalDeposits, goalWithdrawals, investBuys,
      loanInflow, debtPrincipalPaid,
      txs
    };
  }

  // Safely apply (+1) or reverse (-1) side effects of a transaction on goals & debts
  function applyTxSideEffects(baseState, tx, sign = 1) {
    if (!tx) return { goals: baseState.goals, debts: baseState.debts };
    let goals = baseState.goals;
    let debts = baseState.debts;
    const amt = Math.round(Number(tx.amount) || 0);
    if (tx.type === 'GOAL_DEPOSIT' && tx.goalId) {
      goals = goals.map((g) => g.id === tx.goalId ? { ...g, saved: Math.max(0, Math.round(Number(g.saved) || 0) + sign * amt) } : g);
    } else if (tx.type === 'GOAL_WITHDRAW' && tx.goalId && !tx.isCapitalizeOutflow && !tx.isConsumeOutflow) {
      goals = goals.map((g) => g.id === tx.goalId ? { ...g, saved: Math.max(0, Math.round(Number(g.saved) || 0) - sign * amt) } : g);
    } else if (tx.type === 'DEBT_PAYMENT' && tx.debtId) {
      const princ = Math.round(Number(tx.principalAmount ?? amt) || 0);
      debts = debts.map((d) => d.id === tx.debtId ? { ...d, balance: Math.max(0, Math.round(Number(d.balance) || 0) - sign * princ) } : d);
    } else if (tx.type === 'LOAN_DISBURSEMENT' && tx.debtId) {
      debts = debts.map((d) => d.id === tx.debtId ? { ...d, balance: Math.max(0, Math.round(Number(d.balance) || 0) + sign * amt) } : d);
    }
    return { goals, debts };
  }

  function getAvailableYears() {
    const years = new Set([currentMonthKey().slice(0, 4)]);
    for (const t of state.transactions) {
      if (t && /^\d{4}-\d{2}/.test(t.date || '')) years.add(t.date.slice(0, 4));
    }
    return Array.from(years).sort();
  }

  function getSummaryForYear(year) {
    const y = String(year || currentMonthKey().slice(0, 4)).slice(0, 4);
    const months = [];
    let income = 0;
    let expense = 0;
    let goalDeposits = 0;
    let goalWithdrawals = 0;
    let investBuys = 0;
    let loanInflow = 0;
    let debtPrincipalPaid = 0;
    let txCount = 0;
    const incomeByBucket = { AKTIF: 0, PASIF: 0 };
    const expenseByBucket = { TETAP: 0, VARIABEL: 0, DISKRESIONER: 0 };
    const expenseByCat = {};
    const incomeByCat = {};
    const txs = [];

    for (let m = 1; m <= 12; m += 1) {
      const ym = `${y}-${String(m).padStart(2, '0')}`;
      const sm = getSummaryForMonth(ym);
      const count = sm.txs.length;
      income += sm.income;
      expense += sm.expense;
      goalDeposits += sm.goalDeposits;
      goalWithdrawals += sm.goalWithdrawals;
      investBuys += sm.investBuys;
      loanInflow += sm.loanInflow;
      debtPrincipalPaid += sm.debtPrincipalPaid;
      txCount += count;
      incomeByBucket.AKTIF += sm.incomeByBucket.AKTIF;
      incomeByBucket.PASIF += sm.incomeByBucket.PASIF;
      expenseByBucket.TETAP += sm.expenseByBucket.TETAP;
      expenseByBucket.VARIABEL += sm.expenseByBucket.VARIABEL;
      expenseByBucket.DISKRESIONER += sm.expenseByBucket.DISKRESIONER;
      Object.entries(sm.expenseByCat).forEach(([k, v]) => { expenseByCat[k] = (expenseByCat[k] || 0) + v; });
      Object.entries(sm.incomeByCat).forEach(([k, v]) => { incomeByCat[k] = (incomeByCat[k] || 0) + v; });
      txs.push(...sm.txs);
      months.push({
        ym,
        monthIdx: m - 1,
        label: MONTHS_ID[m - 1],
        income: sm.income,
        expense: sm.expense,
        surplus: sm.surplus,
        savingsRate: sm.savingsRate,
        incomeByBucket: sm.incomeByBucket,
        expenseByBucket: sm.expenseByBucket,
        goalDeposits: sm.goalDeposits,
        goalWithdrawals: sm.goalWithdrawals,
        investBuys: sm.investBuys,
        loanInflow: sm.loanInflow,
        debtPrincipalPaid: sm.debtPrincipalPaid,
        txCount: count
      });
    }

    const activeMonths = months.filter((m) => m.txCount > 0 || m.income > 0 || m.expense > 0);
    const activeMonthCount = activeMonths.length;
    const surplus = income - expense;
    const savingsRate = income > 0 ? (surplus / income) * 100 : NaN;
    const divisor = activeMonthCount > 0 ? activeMonthCount : 1;

    const bestIncomeMonth = activeMonths.length
      ? activeMonths.reduce((a, b) => (b.income > a.income ? b : a))
      : null;
    const peakExpenseMonth = activeMonths.length
      ? activeMonths.reduce((a, b) => (b.expense > a.expense ? b : a))
      : null;
    const bestSurplusMonth = activeMonths.length
      ? activeMonths.reduce((a, b) => (b.surplus > a.surplus ? b : a))
      : null;
    const worstSurplusMonth = activeMonths.length
      ? activeMonths.reduce((a, b) => (b.surplus < a.surplus ? b : a))
      : null;

    return {
      year: y,
      months,
      income,
      expense,
      surplus,
      savingsRate,
      incomeByBucket,
      expenseByBucket,
      expenseByCat,
      incomeByCat,
      goalDeposits,
      goalWithdrawals,
      investBuys,
      loanInflow,
      debtPrincipalPaid,
      activeMonthCount,
      txCount,
      avgIncome: activeMonthCount > 0 ? Math.round(income / divisor) : 0,
      avgExpense: activeMonthCount > 0 ? Math.round(expense / divisor) : 0,
      avgSurplus: activeMonthCount > 0 ? Math.round(surplus / divisor) : 0,
      bestIncomeMonth,
      peakExpenseMonth,
      bestSurplusMonth,
      worstSurplusMonth,
      txs
    };
  }

  function getLatestTxMonth() {
    if (!state.transactions.length) return null;
    return [...state.transactions].sort((a, b) => b.date.localeCompare(a.date))[0].date.slice(0, 7);
  }

  // Auto-generate recurring rules for a given YYYY-MM (respecting dismissedPeriods)
  function autoGenerateRecurringForMonth(ym) {
    const today = jakartaTodayIso();
    const todayMonth = today.slice(0, 7);
    if (ym > todayMonth) return 0; // don't generate future months
    const currentDay = ym === todayMonth ? Number(today.slice(8, 10)) : 28;
    const dismissed = new Set(state.dismissedPeriods || []);
    const existingKeys = new Set(state.transactions.map((t) => t.recurringKey).filter(Boolean));
    let created = 0;
    const additions = [];

    for (const r of state.recurringRules) {
      if (!r.active) continue;
      if (r.endMonth && ym > r.endMonth) continue;
      const day = Math.min(28, Math.max(1, Math.round(Number(r.dayOfMonth) || 1)));
      if (day > currentDay) continue;
      const key = `${r.id}::${ym}`;
      if (dismissed.has(key) || existingKeys.has(key)) continue;
      const cat = getCategory(r.categoryId);
      additions.push({
        id: uid('tx'),
        date: clampDay(ym, day),
        type: r.type === 'INCOME' ? 'INCOME' : 'EXPENSE',
        amount: Math.round(Number(r.amount) || 0),
        categoryId: r.categoryId || null,
        category: cat ? cat.name : (r.type === 'INCOME' ? 'Gaji' : 'Pengeluaran Lainnya'),
        note: `${r.title} (Otomatis)`,
        accountId: r.accountId || 'acc_bca',
        toAccountId: null,
        recurringKey: key
      });
      created += 1;
    }

    if (additions.length) {
      saveState({
        ...state,
        transactions: [...additions, ...state.transactions].sort((a, b) => b.date.localeCompare(a.date))
      });
    }
    return created;
  }

  function getUpcomingBillAlerts() {
    return state.annualBills
      .map((b) => {
        const diff = daysUntilIso(b.dueDate);
        let level = null;
        let label = '';
        if (diff < 0) { level = 'overdue'; label = `Lewat ${Math.abs(diff)} hr`; }
        else if (diff <= 7) { level = 'h7'; label = diff === 0 ? 'Hari ini!' : `H-${diff}`; }
        else if (diff <= 14) { level = 'h14'; label = `H-${diff}`; }
        else if (diff <= 30) { level = 'h30'; label = `H-${diff}`; }
        return { ...b, diffDays: diff, level, label };
      })
      .filter((b) => b.level !== null)
      .sort((a, b) => a.diffDays - b.diffDays);
  }

  // External v2 JSON backup detector & converter (e.g., cadangan-keuangan-*.json)
  function isExternalV2Backup(parsed) {
    return Boolean(
      parsed &&
      typeof parsed === 'object' &&
      parsed.v === 2 &&
      parsed.data &&
      typeof parsed.data === 'object' &&
      Array.isArray(parsed.data.tx)
    );
  }

  function guessAccountGroupFromName(name) {
    const n = String(name || '');
    if (/paylater|kredivo|kartu kredit|\bcc\b/i.test(n)) return 'LIABILITY_CARD';
    if (/shopee|gopay|ovo|dana|linkaja/i.test(n)) return 'EWALLET';
    if (/tunai|cash|dompet|kas/i.test(n)) return 'CASH';
    if (/rdn|bibit|pluang|stockbit|bareksa|ajaib/i.test(n)) return 'RDN';
    return 'BANK';
  }

  function normalizeV2AccountKey(name) {
    const clean = String(name || '').trim().toLowerCase();
    if (!clean) return '';
    if (clean === 'tunai' || clean === 'cash' || clean === 'dompet') return 'dompet tunai';
    if (clean === 'spaylater' || clean === 'shopee paylater') return 'spaylater';
    if (clean === 'gopaylater') return 'gopay later';
    if (clean === 'jago') return 'bank jago';
    if (clean === 'cimb') return 'cimb niaga';
    return clean;
  }

  function titleCaseId(raw) {
    const s = String(raw || '').trim();
    if (!s) return '';
    if (s.toUpperCase() === s && s.length <= 4) return s.toUpperCase();
    return s.toLowerCase().replace(/\b([a-z])/g, (m) => m.toUpperCase());
  }

  function mapV2CategoryBucket(groupCode, kind) {
    const g = String(groupCode || '').toLowerCase();
    if (kind === 'INCOME') return g === 'pasif' ? 'PASIF' : 'AKTIF';
    if (g === 'tetap') return 'TETAP';
    if (g === 'gaya') return 'DISKRESIONER';
    return 'VARIABEL';
  }

  function inspectBackupJson(parsed) {
    if (isExternalV2Backup(parsed)) {
      const d = parsed.data;
      const delSet = new Set(Object.keys(d.del && typeof d.del === 'object' ? d.del : {}));
      const validTx = (d.tx || []).filter((t) => t && !delSet.has(t.id));
      const acctNames = new Set();
      validTx.forEach((t) => {
        if (String(t.p || '').trim()) acctNames.add(String(t.p).trim().toUpperCase());
        if (String(t.p2 || '').trim()) acctNames.add(String(t.p2).trim().toUpperCase());
      });
      (Array.isArray(d.accts) ? d.accts : []).forEach((a) => {
        if (a && a.n) acctNames.add(String(a.n).trim().toUpperCase());
      });
      const months = [...new Set(validTx.map((t) => String(t.d || '').slice(0, 7)).filter((m) => /^\d{4}-\d{2}$/.test(m)))].sort();
      return {
        format: 'EXTERNAL_V2',
        exportedAt: parsed.at || '',
        txCount: validTx.length,
        accountCount: acctNames.size,
        goalCount: Array.isArray(d.goals) ? d.goals.filter((g) => g && !delSet.has(g.id)).length : 0,
        debtCount: Array.isArray(d.debts) ? d.debts.filter((x) => x && !delSet.has(x.id)).length : 0,
        annualCount: Array.isArray(d.ins) ? d.ins.filter((x) => x && !delSet.has(x.id)).length : 0,
        investmentCount: Array.isArray(d.assets) ? d.assets.filter((x) => x && !delSet.has(x.id)).length : 0,
        periodFrom: months[0] || '',
        periodTo: months[months.length - 1] || '',
        deletedCount: delSet.size
      };
    }
    if (parsed && typeof parsed === 'object' && Array.isArray(parsed.accounts) && Array.isArray(parsed.transactions)) {
      const months = [...new Set(parsed.transactions.map((t) => String(t.date || '').slice(0, 7)).filter((m) => /^\d{4}-\d{2}$/.test(m)))].sort();
      return {
        format: 'NERACAKU_NATIVE',
        exportedAt: '',
        txCount: parsed.transactions.length,
        accountCount: parsed.accounts.filter((a) => a && a.active !== false).length,
        goalCount: Array.isArray(parsed.goals) ? parsed.goals.length : 0,
        debtCount: Array.isArray(parsed.debts) ? parsed.debts.length : 0,
        annualCount: Array.isArray(parsed.annualBills) ? parsed.annualBills.length : 0,
        investmentCount: Array.isArray(parsed.investments) ? parsed.investments.length : 0,
        periodFrom: months[0] || '',
        periodTo: months[months.length - 1] || '',
        deletedCount: 0
      };
    }
    return null;
  }

  function importExternalV2Backup(parsed, currentState, mode = 'merge', options = {}) {
    if (!isExternalV2Backup(parsed)) throw new Error('Format JSON v2 tidak valid');
    const goalRealizeMode = options.goalRealizeMode === 'CAPITALIZE' ? 'CAPITALIZE' : 'CONSUME';
    const d = parsed.data;
    const delSet = new Set(Object.keys(d.del && typeof d.del === 'object' ? d.del : {}));
    const useMerge = mode === 'merge' && currentState && !currentState.isDemo;

    // 1. Master Accounts
    const baseAccounts = useMerge
      ? currentState.accounts.map((a) => ({ ...a }))
      : PRESET_ACCOUNTS.map((a) => ({ ...a, openingBalance: 0, active: false }));
    const accByKey = new Map();
    baseAccounts.forEach((a) => {
      accByKey.set(normalizeV2AccountKey(a.name), a);
      if (a.id === 'acc_cash') accByKey.set('tunai', a);
      if (a.id === 'acc_jago') accByKey.set('jago', a);
      if (a.id === 'acc_cimb') accByKey.set('cimb', a);
      if (a.id === 'acc_spaylater') accByKey.set('spaylater', a);
      if (a.id === 'acc_gopaylater') accByKey.set('gopaylater', a);
    });
    const touchedAccIds = new Set();

    function resolveAccountId(rawName) {
      const clean = String(rawName || '').trim();
      if (!clean) return '';
      const key = normalizeV2AccountKey(clean);
      const found = accByKey.get(key) || accByKey.get(clean.toLowerCase());
      if (found) {
        found.active = true;
        touchedAccIds.add(found.id);
        return found.id;
      }
      const slug = clean.toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '');
      const created = {
        id: `acc_imp_${slug || uid('x')}`,
        name: titleCaseId(clean),
        group: guessAccountGroupFromName(clean),
        openingBalance: 0,
        active: true
      };
      baseAccounts.push(created);
      accByKey.set(key, created);
      accByKey.set(clean.toLowerCase(), created);
      touchedAccIds.add(created.id);
      return created.id;
    }

    (Array.isArray(d.accts) ? d.accts : []).forEach((a) => {
      if (!a || delSet.has(a.id) || !a.n) return;
      const id = resolveAccountId(a.n);
      if (id && Number.isFinite(Number(a.b || a.openingBalance))) {
        const targetAcc = baseAccounts.find((x) => x.id === id);
        if (targetAcc && (!useMerge || targetAcc.openingBalance === 0)) {
          targetAcc.openingBalance = Math.round(Number(a.b ?? a.openingBalance) || 0);
        }
      }
    });

    // 2. Master Categories
    const categories = useMerge
      ? currentState.categories.map((c) => ({ ...c }))
      : DEFAULT_CATEGORIES.map((c) => ({ ...c }));
    const ensureCategory = (rawName, kind, groupCode) => {
      const clean = String(rawName || '').trim();
      if (!clean || clean === '-' || clean === 'PEMBELIAN TARGET' || clean === 'TABUNGAN') {
        return kind === 'INCOME' ? 'cat_inc_lain' : 'cat_exp_lain';
      }
      const up = clean.toUpperCase();
      if (kind === 'INCOME') {
        if (up === 'GAJI') return 'cat_inc_gaji';
        if (up === 'ADDITIONAL' || up === 'LAIN-LAIN' || up === 'LAINNYA') return 'cat_inc_lain';
        if (up === 'BONUS') return 'cat_inc_bonus';
        if (up === 'DIVIDEN') return 'cat_inc_dividen';
      } else {
        if (up === 'MAKAN') return 'cat_exp_makan';
        if (up === 'BELANJA') return 'cat_exp_belanja';
        if (up === 'HIBURAN') return 'cat_exp_hiburan';
        if (up === 'STNK' || /stnk/i.test(up)) return 'cat_exp_stnk';
        if (up === 'PBB') return 'cat_exp_pbb';
        if (/asuransi|premi/i.test(up)) return 'cat_exp_premi';
        if (/servis/i.test(up)) return 'cat_exp_servis';
        if (up === 'LAIN-LAIN' || up === 'LAINNYA' || up === 'KEBUTUHAN LAIN') return 'cat_exp_lain';
      }
      const existing = categories.find((c) => c.kind === kind && c.name.toLowerCase() === clean.toLowerCase());
      if (existing) return existing.id;
      const slug = clean.toLowerCase().replace(/[^a-z0-9]+/g, '_').replace(/^_|_$/g, '');
      const newCat = {
        id: `cat_imp_${kind === 'INCOME' ? 'inc' : 'exp'}_${slug}`,
        name: titleCaseId(clean),
        kind,
        bucket: mapV2CategoryBucket(groupCode, kind)
      };
      categories.push(newCat);
      return newCat.id;
    };

    // 3. Pre-scan valid transactions for goal deposits & fg realizations
    const validRawTx = (d.tx || []).filter((t) => t && t.id && !delSet.has(t.id));
    const goalDepositSum = {};
    const goalPrimaryAccount = {};
    const goalRealizeTx = {};
    validRawTx.forEach((t) => {
      if (t.t === 'out' && t.goal) {
        const amt = Math.max(0, Math.round(Number(t.a) || 0));
        goalDepositSum[t.goal] = (goalDepositSum[t.goal] || 0) + amt;
        if (t.p && !goalPrimaryAccount[t.goal]) goalPrimaryAccount[t.goal] = resolveAccountId(t.p);
      }
      if (t.t === 'tf' && t.fg) {
        goalRealizeTx[t.fg] = t;
      }
    });

    // 4. Goals & Fixed Assets
    const goalMap = new Map();
    if (useMerge) {
      currentState.goals.forEach((g) => {
        if (!delSet.has(g.id)) goalMap.set(g.id, { ...g });
      });
    }
    const fixedAssetMap = new Map();
    if (useMerge) {
      currentState.fixedAssets.forEach((fa) => {
        if (!delSet.has(fa.id)) fixedAssetMap.set(fa.id, { ...fa });
      });
    }

    (Array.isArray(d.goals) ? d.goals : []).forEach((g) => {
      if (!g || !g.id || delSet.has(g.id)) return;
      const deposits = goalDepositSum[g.id] || 0;
      const realized = goalRealizeTx[g.id] || null;
      const saved = Math.max(Math.round(Number(g.nw) || 0), deposits, realized ? Math.round(Number(realized.a) || 0) : 0);
      const isRealized = Boolean(g.done || realized);
      const storageAccountId = goalPrimaryAccount[g.id] || resolveAccountId('SEABANK') || 'acc_bca';
      const isEmergency = /darurat/i.test(g.n || '') || g.kind === 'darurat';
      const isRecv = /piutang|talangan/i.test(g.n || '') || g.kind === 'piutang';

      goalMap.set(g.id, {
        id: g.id,
        name: String(g.n || 'Target'),
        kind: isEmergency ? 'EMERGENCY' : (isRecv ? 'OTHER_RECEIVABLE' : 'SINKING_TARGET'),
        storageAccountId,
        target: Math.max(0, Math.round(Number(g.tg) || saved)),
        saved,
        status: isRealized ? 'REALIZED' : 'ACTIVE',
        realizeMode: realized ? goalRealizeMode : undefined,
        profile: d.prof && d.prof.fam ? 'FAMILY' : 'SINGLE',
        monthsMultiplier: d.prof && d.prof.fam ? 12 : 6
      });

      if (realized && goalRealizeMode === 'CAPITALIZE') {
        const faVal = Math.max(0, Math.round(Number(realized.a) || saved));
        if (faVal > 0) {
          fixedAssetMap.set(`fa_${g.id}`, {
            id: `fa_${g.id}`,
            name: String(realized.desc || g.n || 'Aset Tetap'),
            value: faVal,
            acquiredDate: /^\d{4}-\d{2}-\d{2}$/.test(realized.d || '') ? realized.d : jakartaTodayIso()
          });
        }
      }
    });

    // 5. Debts
    const debtMap = new Map();
    if (useMerge) {
      currentState.debts.forEach((x) => {
        if (!delSet.has(x.id)) debtMap.set(x.id, { ...x });
      });
    }
    (Array.isArray(d.debts) ? d.debts : []).forEach((x) => {
      if (!x || !x.id || delSet.has(x.id)) return;
      const monthlyDue = Math.max(0, Math.round(Number(x.cic) || 0));
      const months = Math.max(0, Math.round(Number(x.m) || 0));
      const principalRaw = Number(x.v) > 0
        ? Number(x.v)
        : (Number(x.acct) > 0 ? Number(x.acct) : monthlyDue * months);
      debtMap.set(x.id, {
        id: x.id,
        name: String(x.n || 'Utang'),
        balance: Math.max(0, Math.round(principalRaw || 0)),
        monthlyDue,
        interestRate: Number(x.r) || 0
      });
    });

    // 6. Annual Bills (data.ins -> Sinking Fund Tahunan, separating STNK vs Premi Asuransi)
    const annualMap = new Map();
    if (useMerge) {
      currentState.annualBills.forEach((b) => {
        if (!delSet.has(b.id)) annualMap.set(b.id, { ...b });
      });
    }
    (Array.isArray(d.ins) ? d.ins : []).forEach((b) => {
      if (!b || !b.id || delSet.has(b.id)) return;
      const name = String(b.n || 'Tagihan Tahunan').replace(/premi\s*stnk/gi, 'Pajak Tahunan (STNK)');
      const isStnk = /stnk|pajak/i.test(name);
      const isServis = /servis|oli/i.test(name);
      const isPbb = /pbb/i.test(name);
      const categoryId = isStnk ? 'cat_exp_stnk' : (isServis ? 'cat_exp_servis' : (isPbb ? 'cat_exp_pbb' : 'cat_exp_premi'));
      const payAcc = touchedAccIds.has('acc_bca')
        ? 'acc_bca'
        : (Array.from(touchedAccIds)[0] || 'acc_bca');
      annualMap.set(b.id, {
        id: b.id,
        name,
        categoryId,
        annualAmount: Math.max(0, Math.round(Number(b.up || b.pr || 0))),
        dueDate: /^\d{4}-\d{2}-\d{2}$/.test(b.d || '') ? b.d : jakartaTodayIso(),
        accountId: payAcc,
        notes: String(b.k || '').trim()
      });
    });

    // 7. Transactions
    const txMap = new Map();
    if (useMerge) {
      currentState.transactions.forEach((t) => {
        if (!delSet.has(t.id)) txMap.set(t.id, { ...t });
      });
    }
    const debtById = Object.fromEntries(Array.from(debtMap.values()).map((x) => [x.id, x]));
    const goalById = Object.fromEntries(Array.from(goalMap.values()).map((g) => [g.id, g]));

    validRawTx.forEach((t) => {
      const amt = Math.max(0, Math.round(Number(t.a) || 0));
      const date = /^\d{4}-\d{2}-\d{2}$/.test(t.d || '') ? t.d : jakartaTodayIso();
      const desc = String(t.desc || '').trim();

      if (t.t === 'tf' && t.fg) {
        // Goal Realization: either Consumption (not an asset) or Capitalize as Fixed Asset
        const goal = goalById[t.fg];
        const storageId = goal?.storageAccountId || resolveAccountId('SEABANK') || 'acc_bca';
        const isConsume = goalRealizeMode === 'CONSUME';
        txMap.set(t.id, {
          id: t.id,
          date,
          type: 'GOAL_WITHDRAW',
          amount: amt,
          categoryId: isConsume ? 'cat_exp_lain' : null,
          category: isConsume ? 'Konsumsi Target' : 'Pembelian Target',
          note: isConsume
            ? (desc ? `Konsumsi Target: ${desc}` : 'Pembelian Target (Bukan Aset)')
            : (desc ? `Kapitalisasi Aset: ${desc}` : 'Kapitalisasi Target ke Aset Tetap'),
          accountId: storageId,
          toAccountId: null,
          goalId: t.fg,
          ...(isConsume ? { isConsumeOutflow: true } : { isCapitalizeOutflow: true })
        });
        return;
      }

      if (t.t === 'tf') {
        const fromId = resolveAccountId(t.p);
        const toId = resolveAccountId(t.p2);
        if (!fromId || !toId || fromId === toId) return;
        txMap.set(t.id, {
          id: t.id,
          date,
          type: 'TRANSFER',
          amount: amt,
          categoryId: null,
          category: 'Mutasi / Transfer',
          note: desc && desc.toUpperCase() !== 'TF' ? desc : 'Mutasi / Transfer',
          accountId: fromId,
          toAccountId: toId
        });
        return;
      }

      if (t.t === 'in' && t.ld) {
        // Loan disbursement: increases cash account, links to existing debt (NO Income inflation!)
        const accId = resolveAccountId(t.p) || Array.from(touchedAccIds)[0] || 'acc_bca';
        txMap.set(t.id, {
          id: t.id,
          date,
          type: 'LOAN_DISBURSEMENT',
          amount: amt,
          categoryId: null,
          category: 'Pencairan Pinjaman',
          note: desc || `Pencairan Pinjaman${debtById[t.ld] ? `: ${debtById[t.ld].name}` : ''}`,
          accountId: accId,
          toAccountId: null,
          debtId: t.ld
        });
        return;
      }

      if (t.t === 'in') {
        const accId = resolveAccountId(t.p) || Array.from(touchedAccIds)[0] || 'acc_bca';
        const catId = ensureCategory(t.c, 'INCOME', t.g);
        const catObj = categories.find((c) => c.id === catId);
        const note = desc || catObj?.name || 'Pemasukan';
        txMap.set(t.id, {
          id: t.id,
          date,
          type: 'INCOME',
          amount: amt,
          categoryId: catId,
          category: catObj ? catObj.name : 'Pemasukan Lainnya',
          note,
          accountId: accId,
          toAccountId: null
        });
        return;
      }

      if (t.t === 'out' && t.goal) {
        const accId = resolveAccountId(t.p) || goalById[t.goal]?.storageAccountId || 'acc_bca';
        txMap.set(t.id, {
          id: t.id,
          date,
          type: 'GOAL_DEPOSIT',
          amount: amt,
          categoryId: null,
          category: 'Setor Target',
          note: desc || `Setor Target: ${goalById[t.goal]?.name || 'Tabungan'}`,
          accountId: accId,
          toAccountId: null,
          goalId: t.goal
        });
        return;
      }

      if (t.t === 'out') {
        const accId = resolveAccountId(t.p) || Array.from(touchedAccIds)[0] || 'acc_bca';
        const catId = ensureCategory(t.c, 'EXPENSE', t.g);
        const catObj = categories.find((c) => c.id === catId);
        txMap.set(t.id, {
          id: t.id,
          date,
          type: 'EXPENSE',
          amount: amt,
          categoryId: catId,
          category: catObj ? catObj.name : 'Pengeluaran Lainnya',
          note: desc || catObj?.name || 'Pengeluaran',
          accountId: accId,
          toAccountId: null
        });
      }
    });

    // 8. Budget Allocation Lines (pick latest month)
    let budgetConfig = useMerge ? { ...currentState.budgetConfig } : { ...buildEmptyState().budgetConfig };
    const lines = Array.isArray(d.lines) ? d.lines : [];
    const lineMonths = [...new Set(lines.map((l) => l && l.m).filter((m) => /^\d{4}-\d{2}$/.test(m || '')))].sort();
    if (lineMonths.length) {
      const latestLineMonth = lineMonths[lineMonths.length - 1];
      const latestLines = lines.filter((l) => l && l.m === latestLineMonth && l.k === 'pct');
      if (latestLines.length) {
        const alloc = { TETAP: 0, VARIABEL: 0, DISKRESIONER: 0, TABUNGAN: 0, CADANGAN: 0 };
        latestLines.forEach((l) => {
          const n = String(l.n || '').toUpperCase();
          const v = Math.max(0, Number(l.v) || 0);
          if (n === 'TABUNGAN' || n === 'INVESTASI') alloc.TABUNGAN += v;
          else if (n === 'HIBURAN') alloc.DISKRESIONER += v;
          else if (n === 'DANA DARURAT' || n === 'CADANGAN' || n === 'LAIN-LAIN') alloc.CADANGAN += v;
          else if (n === 'TETAP' || n === 'CICILAN') alloc.TETAP += v;
          else alloc.VARIABEL += v;
        });
        budgetConfig = {
          ...budgetConfig,
          preset: 'CUSTOM',
          unit: 'PCT',
          allocations: alloc
        };
      }
    }

    // 9. Preserve investments, recurringRules, usdToIdrRate
    const investments = useMerge ? currentState.investments.map((i) => ({ ...i })) : [];
    const recurringRules = useMerge ? currentState.recurringRules.map((r) => ({ ...r })) : [];

    return migrateState({
      schemaVersion: 4,
      isDemo: false,
      accounts: baseAccounts,
      categories,
      debts: Array.from(debtMap.values()),
      goals: Array.from(goalMap.values()),
      investments,
      fixedAssets: Array.from(fixedAssetMap.values()),
      recurringRules,
      dismissedPeriods: useMerge ? [...(currentState.dismissedPeriods || [])] : [],
      annualBills: Array.from(annualMap.values()),
      budgetConfig,
      usdToIdrRate: useMerge ? currentState.usdToIdrRate : 16200,
      transactions: Array.from(txMap.values()).sort((a, b) => b.date.localeCompare(a.date))
    });
  }

  window.NeracaKuState = {
    STORAGE_KEY,
    MONTHS_ID,
    MONTHS_FULL_ID,
    ACCOUNT_GROUP_META,
    PRESET_ACCOUNTS,
    DEFAULT_CATEGORIES,
    INSTRUMENT_META,
    TX_TYPE_META,
    ACCENT_PRESETS,
    get: () => state,
    save: saveState,
    resetToDemo: () => { saveState(buildDemoState()); return state; },
    resetToEmpty: () => { saveState(buildEmptyState()); return state; },
    migrate: migrateState,
    isExternalV2Backup,
    inspectBackupJson,
    importExternalV2Backup,
    getTheme: () => themePrefs,
    saveTheme: saveThemePrefs,
    isPrivate: () => privacyMode,
    contrastInk,
    hexToRgb,
    esc,
    uid,
    jakartaTodayIso,
    currentMonthKey,
    daysInMonth,
    shiftMonth,
    clampDay,
    formatMonthFull,
    formatMonthShort,
    formatDateId,
    formatDateShortId,
    formatRp,
    formatRpRaw,
    formatRpCompact,
    formatPct,
    parseAmountId,
    parseDecimal,
    largestRemainderPercents,
    daysUntilIso,
    getAccount,
    getCategory,
    getCategoryBucket,
    computeAccountBalance,
    getAccountLedger,
    getAllocatedForAccount,
    computeInvestmentValuation,
    getPortfolioSummary,
    getNetWorthData,
    getMonthlyAnnualReserve,
    getMandatoryMonthlyDebtDue,
    getSummaryForMonth,
    getSummaryForYear,
    getAvailableYears,
    getLatestTxMonth,
    applyTxSideEffects,
    autoGenerateRecurringForMonth,
    getUpcomingBillAlerts
  };
})();
