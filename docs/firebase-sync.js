// NeracaKu Web/PWA — Offline-First Firebase Firestore Cloud Sync
// Shares the exact same named database & schema as the Android Native app.
(() => {
  'use strict';

  const FIREBASE_CONFIG = {
    apiKey: 'AIzaSyAj34jxoOmPxi65QIWw1fMWeUpoOBM2KSE',
    authDomain: 'gen-lang-client-0361119445.firebaseapp.com',
    projectId: 'gen-lang-client-0361119445',
    storageBucket: 'gen-lang-client-0361119445.firebasestorage.app',
    messagingSenderId: '688715763222'
  };
  const DATABASE_ID = 'ai-studio-android-neracaku-38300e2c-97b0-4373-836a-5951164a4f0c';
  const PENDING_KEY = 'neracaku_pending_sync_v1';
  const SDK_VER = '11.6.1';

  let sdk = null; // { app, auth, db, fns }
  let currentUser = null;
  let unsubscribers = [];
  let knownRemoteIds = { accounts: new Set(), transactions: new Set(), goals: new Set(), debts: new Set() };
  let isSyncing = false;
  let lastSyncTime = null;
  let lastError = null;
  let onStateChangeCb = null;
  let onRemoteMergeCb = null;
  let initPromise = null;

  function loadPending() {
    try {
      const raw = localStorage.getItem(PENDING_KEY);
      const parsed = raw ? JSON.parse(raw) : [];
      return Array.isArray(parsed) ? parsed : [];
    } catch (_) {
      return [];
    }
  }

  function savePending(list) {
    try {
      localStorage.setItem(PENDING_KEY, JSON.stringify(list));
    } catch (_) {}
  }

  function sanitizeId(raw) {
    const cleaned = String(raw || '').replace(/[^a-zA-Z0-9_\-]/g, '_').slice(0, 128);
    return cleaned || `doc_${Date.now()}`;
  }

  function timeLabel() {
    return new Intl.DateTimeFormat('id-ID', {
      hour: '2-digit',
      minute: '2-digit',
      hour12: false
    }).format(new Date());
  }

  function emitStatus() {
    if (!onStateChangeCb) return;
    const pendingCount = loadPending().length;
    onStateChangeCb({
      signedIn: !!currentUser,
      email: currentUser ? (currentUser.email || '') : '',
      online: navigator.onLine,
      syncing: isSyncing,
      pendingCount,
      lastSyncTime,
      lastError
    });
  }

  async function ensureSdk() {
    if (sdk) return sdk;
    if (initPromise) return initPromise;
    if (!navigator.onLine) {
      throw new Error('Perangkat sedang offline. Data tetap tersimpan lokal.');
    }
    initPromise = (async () => {
      const [appMod, authMod, fsMod] = await Promise.all([
        import(`https://www.gstatic.com/firebasejs/${SDK_VER}/firebase-app.js`),
        import(`https://www.gstatic.com/firebasejs/${SDK_VER}/firebase-auth.js`),
        import(`https://www.gstatic.com/firebasejs/${SDK_VER}/firebase-firestore.js`)
      ]);
      const app = appMod.getApps().length ? appMod.getApps()[0] : appMod.initializeApp(FIREBASE_CONFIG);
      const auth = authMod.getAuth(app);
      let db;
      try {
        db = fsMod.initializeFirestore(app, {
          localCache: fsMod.persistentLocalCache({
            tabManager: fsMod.persistentMultipleTabManager()
          })
        }, DATABASE_ID);
      } catch (_) {
        db = fsMod.getFirestore(app, DATABASE_ID);
      }
      sdk = { app, auth, db, authMod, fsMod };

      authMod.onAuthStateChanged(auth, (user) => {
        currentUser = user || null;
        lastError = null;
        stopListeners();
        if (currentUser) {
          startListeners(currentUser.uid);
          if (navigator.onLine) flushPending();
        }
        emitStatus();
      });

      return sdk;
    })().catch((err) => {
      initPromise = null;
      throw err;
    });
    return initPromise;
  }

  function stopListeners() {
    unsubscribers.forEach((u) => {
      try { u(); } catch (_) {}
    });
    unsubscribers = [];
  }

  function startListeners(uid) {
    if (!sdk) return;
    const { db, fsMod } = sdk;
    const collections = ['accounts', 'transactions', 'goals', 'debts'];
    collections.forEach((colName) => {
      const ref = fsMod.collection(db, 'users', uid, colName);
      const unsub = fsMod.onSnapshot(ref, (snap) => {
        const items = [];
        const idSet = new Set();
        snap.forEach((d) => {
          idSet.add(d.id);
          items.push({ id: d.id, ...d.data({ serverTimestamps: 'estimate' }) });
        });
        knownRemoteIds[colName] = idSet;
        if (onRemoteMergeCb) onRemoteMergeCb(colName, items);
        if (!snap.metadata.fromCache && navigator.onLine) {
          lastSyncTime = timeLabel();
          lastError = null;
        }
        emitStatus();
      }, (err) => {
        lastError = err && err.message ? err.message : 'Gagal sinkronisasi.';
        emitStatus();
      });
      unsubscribers.push(unsub);
    });
  }

  function enqueue(op) {
    const list = loadPending();
    const key = `${op.collection}/${op.id}`;
    const next = list.filter((item) => `${item.collection}/${item.id}` !== key);
    next.push({ ...op, queuedAt: Date.now() });
    savePending(next);
    emitStatus();
    if (navigator.onLine && currentUser) {
      flushPending();
    }
  }

  function todayJakartaIso() {
    try {
      return new Intl.DateTimeFormat('en-CA', {
        timeZone: 'Asia/Jakarta',
        year: 'numeric',
        month: '2-digit',
        day: '2-digit'
      }).format(new Date());
    } catch (_) {
      return new Date().toISOString().slice(0, 10);
    }
  }

  function buildCloudBody(op, nowTs) {
    if (op.collection === 'accounts') {
      return {
        name: String(op.data.name || 'Akun').trim().slice(0, 100),
        kind: (op.data.kind === 'INVESTASI' || op.data.group === 'RDN') ? 'INVESTASI' : 'KAS',
        openingBalance: Math.round(Number(op.data.openingBalance) || 0),
        updatedAt: nowTs
      };
    }
    if (op.collection === 'transactions') {
      const safeDate = /^\d{4}-\d{2}-\d{2}$/.test(op.data.date || '') ? op.data.date : todayJakartaIso();
      const safeType = ['INCOME', 'EXPENSE', 'TRANSFER'].includes(op.data.type) ? op.data.type : 'EXPENSE';
      const body = {
        date: safeDate,
        txType: safeType,
        amount: Math.max(0, Math.round(Number(op.data.amount) || 0)),
        category: String(op.data.category || 'Lainnya').trim().slice(0, 80),
        note: String(op.data.note || '').trim().slice(0, 300),
        accountId: sanitizeId(op.data.accountId || 'acc_bca'),
        updatedAt: nowTs
      };
      if (op.data.toAccountId) body.toAccountId = sanitizeId(op.data.toAccountId);
      return body;
    }
    if (op.collection === 'goals') {
      return {
        name: String(op.data.name || 'Target').trim().slice(0, 100),
        target: Math.max(0, Math.round(Number(op.data.target) || 0)),
        saved: Math.max(0, Math.round(Number(op.data.saved) || 0)),
        updatedAt: nowTs
      };
    }
    if (op.collection === 'debts') {
      return {
        name: String(op.data.name || 'Utang').trim().slice(0, 100),
        balance: Math.max(0, Math.round(Number(op.data.balance) || 0)),
        monthlyDue: Math.max(0, Math.round(Number(op.data.monthlyDue) || 0)),
        updatedAt: nowTs
      };
    }
    return null;
  }

  async function writeOpToCloud(uid, op) {
    const { db, fsMod } = await ensureSdk();
    const docId = sanitizeId(op.id);
    const ref = fsMod.doc(db, 'users', uid, op.collection, docId);
    if (op.action === 'delete') {
      await fsMod.deleteDoc(ref);
      knownRemoteIds[op.collection]?.delete(docId);
      return;
    }
    const existingSnap = await fsMod.getDoc(ref);
    const nowTs = fsMod.serverTimestamp();
    const body = buildCloudBody(op, nowTs);
    if (!body) return;
    if (existingSnap.exists()) await fsMod.updateDoc(ref, body);
    else await fsMod.setDoc(ref, { userId: uid, ...body, createdAt: nowTs });
    knownRemoteIds[op.collection]?.add(docId);
  }

  async function flushPending() {
    if (isSyncing || !currentUser || !navigator.onLine) return { ok: false, pending: loadPending().length };
    const queue = loadPending();
    if (!queue.length) {
      lastSyncTime = timeLabel();
      emitStatus();
      return { ok: true, synced: 0, pending: 0 };
    }
    isSyncing = true;
    lastError = null;
    emitStatus();
    const remaining = [];
    let synced = 0;
    const CHUNK = 350;
    try {
      const { db, fsMod } = await ensureSdk();
      for (let i = 0; i < queue.length; i += CHUNK) {
        const chunk = queue.slice(i, i + CHUNK);
        if (typeof fsMod.writeBatch === 'function') {
          try {
            const batch = fsMod.writeBatch(db);
            const nowTs = fsMod.serverTimestamp();
            for (const op of chunk) {
              const docId = sanitizeId(op.id);
              const ref = fsMod.doc(db, 'users', currentUser.uid, op.collection, docId);
              if (op.action === 'delete') {
                batch.delete(ref);
              } else {
                const body = buildCloudBody(op, nowTs);
                if (!body) continue;
                const exists = knownRemoteIds[op.collection]?.has(docId);
                if (exists) batch.update(ref, body);
                else batch.set(ref, { userId: currentUser.uid, ...body, createdAt: nowTs });
              }
            }
            await batch.commit();
            chunk.forEach((op) => {
              const docId = sanitizeId(op.id);
              if (op.action === 'delete') knownRemoteIds[op.collection]?.delete(docId);
              else knownRemoteIds[op.collection]?.add(docId);
            });
            synced += chunk.length;
            continue;
          } catch (_) {
            // Fallback to individual getDoc+setDoc/updateDoc when remote existence differs from cache
          }
        }
        for (const op of chunk) {
          try {
            await writeOpToCloud(currentUser.uid, op);
            synced++;
          } catch (err) {
            remaining.push(op);
            lastError = err && err.message ? err.message : 'Sebagian data gagal dikirim.';
          }
        }
      }
      savePending(remaining);
      if (remaining.length === 0) {
        lastSyncTime = timeLabel();
      }
    } finally {
      isSyncing = false;
      emitStatus();
    }
    return { ok: remaining.length === 0, synced, pending: remaining.length };
  }

  async function pushFullLocalState(localState) {
    if (!localState) return { ok: false, synced: 0, pending: 0 };
    const queueMap = new Map();
    loadPending().forEach((item) => queueMap.set(`${item.collection}/${item.id}`, item));
    const pushItem = (collection, data) => {
      if (!data || !data.id) return;
      queueMap.set(`${collection}/${data.id}`, { collection, id: data.id, action: 'upsert', data, queuedAt: Date.now() });
    };
    (localState.accounts || []).forEach((a) => pushItem('accounts', a));
    (localState.goals || []).forEach((g) => pushItem('goals', g));
    (localState.debts || []).forEach((d) => pushItem('debts', d));
    (localState.transactions || []).forEach((t) => pushItem('transactions', t));
    savePending(Array.from(queueMap.values()));
    emitStatus();
    return flushPending();
  }

  async function signInWithGoogle() {
    const { auth, authMod } = await ensureSdk();
    const provider = new authMod.GoogleAuthProvider();
    try {
      await authMod.signInWithPopup(auth, provider);
    } catch (err) {
      if (err && (err.code === 'auth/popup-blocked' || err.code === 'auth/operation-not-supported-in-this-environment')) {
        await authMod.signInWithRedirect(auth, provider);
      } else if (err && err.code === 'auth/unauthorized-domain') {
        lastError = 'Tambahkan domain situs ini (katalisator23.github.io) di Firebase Console → Authentication → Settings → Authorized domains.';
        emitStatus();
        throw new Error(lastError);
      } else {
        throw err;
      }
    }
  }

  async function signOut() {
    stopListeners();
    if (sdk) {
      await sdk.authMod.signOut(sdk.auth);
    }
    currentUser = null;
    lastSyncTime = null;
    emitStatus();
  }

  window.addEventListener('online', () => {
    emitStatus();
    if (currentUser) flushPending();
    else ensureSdk().catch(() => {});
  });
  window.addEventListener('offline', () => emitStatus());

  window.NeracaKuCloud = {
    init({ onStateChange, onRemoteMerge }) {
      onStateChangeCb = onStateChange;
      onRemoteMergeCb = onRemoteMerge;
      emitStatus();
      if (navigator.onLine) {
        ensureSdk().catch(() => {});
      }
    },
    signInWithGoogle,
    signOut,
    enqueue,
    flushPending,
    pushFullLocalState,
    getPendingOps() {
      return loadPending();
    },
    getStatus() {
      return {
        signedIn: !!currentUser,
        email: currentUser ? (currentUser.email || '') : '',
        online: navigator.onLine,
        syncing: isSyncing,
        pendingCount: loadPending().length,
        lastSyncTime,
        lastError
      };
    }
  };
})();
