// SERVER TIRUAN HANYA UNTUK PENGUJIAN LOKAL. Bukan backend asli.
// Jalankan:  node mock-server.js     (Node.js 16+, tanpa dependency)
// Emulator Android mengakses laptop lewat  http://10.0.2.2:3000/
//
// Notifikasi : butuh header "Authorization: Bearer dev-token" (selain itu 401)
// Profil     : TANPA token. Profil dibuat otomatis untuk id apa pun yang diminta.
const http = require('http');
const PORT = 3000;
const min = 60 * 1000, hour = 60 * min, day = 24 * hour;
const now = Date.now();

const notifications = [
  { id: 'ntf-001', userId: 'u1', requestId: 'req-001', foodId: 'food-001', title: 'Permintaan Baru Masuk',
    message: 'Dimas Anggara mengajukan 1 porsi Nasi Kotak Ayam Bakar.', type: 'REQUEST_NEW', isRead: false, createdAt: now - 10 * min },
  { id: 'ntf-002', userId: 'u1', requestId: 'req-002', foodId: 'food-002', title: 'Pengingat Pengambilan Makanan',
    message: 'Waktunya mengambil Nasi Kotak di Gedung F FILKOM UB sebelum 18.00 WIB.', type: 'PICKUP_REMINDER', isRead: false, createdAt: now - 45 * min },
  { id: 'ntf-003', userId: 'u1', requestId: 'req-003', foodId: 'food-003', title: 'Permintaan Makanan Disetujui',
    message: 'Resto Sambal Hijau menyetujui permintaanmu. Tiket pengambilan kini aktif.', type: 'REQUEST_APPROVED', isRead: true, createdAt: now - 2 * hour },
  { id: 'ntf-004', userId: 'u1', requestId: 'req-004', foodId: 'food-004', title: 'Permintaan Belum Disetujui',
    message: 'Maaf, permintaan Pisang Cavendish tidak dapat disetujui karena kuota habis.', type: 'REQUEST_REJECTED', isRead: true, createdAt: now - 1 * day },
  { id: 'ntf-005', userId: 'u1', requestId: 'req-005', foodId: 'food-005', title: 'Pengambilan Selesai',
    message: 'Kamu telah menerima 1 porsi Snack Box. Terima kasih telah mengurangi limbah makanan.', type: 'PICKUP_COMPLETED', isRead: true, createdAt: now - 2 * day },
  { id: 'ntf-006', userId: 'u1', requestId: null, foodId: 'food-006', title: 'Makanan Baru di Sekitarmu',
    message: 'Ada Roti Manis & Pastry baru dibagikan 1.2 km dari lokasimu.', type: 'NEW_FOOD', isRead: false, createdAt: now - 3 * hour }
];

const users = {}; // id -> profil (dibuat otomatis)
const getUser = (id) => users[id] || (users[id] = {
  id, name: 'Pengguna Uji', email: 'uji@sharebite.id', phone: '+62 812-3456-7890', photoUrl: null
});
const stats = { sharedPortions: 28, receivedPortions: 14, savedFoodKg: 21.4 };

const send = (res, code, body) => {
  res.writeHead(code, { 'Content-Type': 'application/json' });
  res.end(JSON.stringify(body));
};

http.createServer((req, res) => {
  const path = req.url.split('?')[0].replace(/\/+$/, '');
  console.log(req.method, path, req.headers.authorization || '(tanpa token)');
  let raw = '';
  req.on('data', c => raw += c);
  req.on('end', () => setTimeout(() => {
    // ---------- PROFIL (tanpa token) ----------
    let m = path.match(/^\/users\/([^/]+)$/);
    if (m && req.method === 'GET') return send(res, 200, getUser(decodeURIComponent(m[1])));
    if (m && req.method === 'PATCH') {
      let body; try { body = JSON.parse(raw || '{}'); } catch (e) { return send(res, 400, { message: 'JSON salah' }); }
      const u = getUser(decodeURIComponent(m[1]));
      if (typeof body.name === 'string') u.name = body.name;
      if (typeof body.phone === 'string') u.phone = body.phone;
      return send(res, 200, u);
    }
    m = path.match(/^\/users\/([^/]+)\/stats$/);
    if (m && req.method === 'GET') return send(res, 200, stats);

    // ---------- NOTIFIKASI (butuh token) ----------
    if (path.startsWith('/notifications')) {
      if (req.headers.authorization !== 'Bearer dev-token') return send(res, 401, { message: 'Unauthorized' });
      if (req.method === 'GET' && path === '/notifications') return send(res, 200, notifications);
      if (req.method === 'PATCH' && path === '/notifications/read-all') {
        let n = 0; notifications.forEach(x => { if (!x.isRead) { x.isRead = true; n++; } });
        return send(res, 200, { updated: n });
      }
      m = path.match(/^\/notifications\/([^/]+)\/read$/);
      if (req.method === 'PATCH' && m) {
        const item = notifications.find(x => x.id === m[1]);
        if (!item) return send(res, 404, { message: 'Not found' });
        item.isRead = true;
        return send(res, 200, item);
      }
    }
    send(res, 404, { message: 'Route tidak ada' });
  }, 400));
}).listen(PORT, () => console.log('Mock server aktif di http://localhost:' + PORT));