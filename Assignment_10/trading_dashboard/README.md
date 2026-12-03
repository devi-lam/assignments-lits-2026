# Tradeview Dashboard

Dashboard watchlist saham sederhana yang dibuat dengan HTML, CSS, dan JavaScript murni. Aplikasi ini menampilkan harga saham simulasi, perubahan harga, dan tren untuk setiap saham di watchlist.

**Live demo:** [trading-dashboard-devi.netlify.app](https://trading-dashboard-devi.netlify.app/#)

## Fitur

- Mencari saham berdasarkan simbol atau nama perusahaan.
- Melihat harga, perubahan harga, persentase perubahan, dan grafik tren.
- Menghapus saham dari watchlist.
- Memperbarui harga secara manual atau otomatis setiap 30 detik.
- Menyimpan watchlist di `localStorage` browser dengan key `tradingWatchlist`.
- Menampilkan pemberitahuan jika pembaruan harga gagal.

## Menjalankan secara lokal

Tidak diperlukan instalasi dependency atau proses build.

1. Buka terminal di root repository.
2. Jalankan server web lokal:

   ```powershell
   py -m http.server 8000 --directory Assignment_10\trading_dashboard
   ```

3. Buka <http://localhost:8000>.

Alternatifnya, buka `index.html` langsung di browser atau gunakan ekstensi VS Code Live Server.

## Data harga

Harga berasal dari API simulasi di `js/api.js`, bukan data pasar aktual. Perubahan harga dibuat secara acak setiap kali data diperbarui. Untuk memakai data pasar sungguhan, ganti fungsi `fetchStockPrice` dengan integrasi ke penyedia API yang sesuai.

## Deploy ke Netlify

Hubungkan repository ke Netlify, lalu gunakan pengaturan berikut:

- **Base directory:** kosong
- **Build command:** kosong
- **Publish directory:** `Assignment_10/trading_dashboard`

Pastikan folder proyek sudah di-commit dan di-push ke repository. Netlify akan menerbitkan `index.html` dan aset statisnya tanpa proses build.