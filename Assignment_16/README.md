# Assignment 16: Trading Platform Security

Sistem autentikasi dan otorisasi untuk platform trading berbasis **Quarkus**, terdiri dari dua service:

| Service | Port | Fungsi |
|---|---|---|
| `portfolio-service` | 8081 | Registrasi, login (JWT), trading dengan role-based access, manajemen user, valuasi portfolio |
| `market-data-service` | 8082 | Menyediakan harga saham, dilindungi OAuth 2.0 (Keycloak) |
| Keycloak (Dev Services) | 8180 | Authorization server untuk client credentials flow |

**Nama:** _isi nama_  
**NIM:** _isi NIM_

---

## Isi Assignment

### Exercise 16.1: Authentication dengan JWT
- Entity `TradingUser` dan enum `TradingRole`
- `AuthResource` (register dan login) dengan hashing bcrypt dan account lockout
- `PasswordPolicy` yang menolak password lemah (`WEAK_PASSWORD`)
- `TokenService` untuk menerbitkan JWT
- Path policy: semua `/api/*` wajib terautentikasi, kecuali `/api/auth/*`

### Exercise 16.2: Role-Based Access Control
- `TradingResource` dan `TradingService` dengan `@RolesAllowed`
- Audit log (`SecurityAuditLog`, `AuditService`) untuk event `TRADE`, `DENIED`, `CONFIG`
- `AdminBootstrap` (membuat user `admin` saat startup) dan `AdminUserResource`
- Tes otomatis dengan `quarkus-test-security`

### Exercise 16.3: OAuth 2.0 Client Credentials
- `market-data-service` memakai `quarkus-oidc` dan `@Authenticated` pada `PriceResource`
- `portfolio-service` memakai `oidc-client` dan `rest-client-oidc-filter`, dengan `@OidcClientFilter` pada `MarketDataClient`
- Keycloak dijalankan otomatis oleh Dev Services

> `quarkus-oidc` dan `quarkus-smallrye-jwt` tidak dipasang bersamaan di satu service.

---

## Arsitektur

```
Client ──JWT──▶ portfolio-service (8081)
                    │
                    │ Bearer token (client credentials)
                    ▼
              market-data-service (8082) ◀──── Keycloak (8180)
                                                 realm: quarkus
                                                 client: quarkus-app
```

`portfolio-service` mengambil token dari Keycloak sendiri saat memanggil `market-data-service`, tanpa meneruskan token user.

---

## Prasyarat

- JDK (proyek dijalankan dengan JDK 25)
- Quarkus CLI atau Maven wrapper (`mvnw`)
- **Docker Desktop berjalan** (dibutuhkan Dev Services untuk Keycloak)
- PowerShell (perintah di bawah ditulis untuk Windows)

---

## Konfigurasi penting

### `portfolio-service` (`application.properties`)

```properties
quarkus.http.port=8081

# Password admin awal (dibaca AdminBootstrap). Wajib lolos PasswordPolicy.
trading.admin.password=<password-admin-anda>

# OIDC client untuk memanggil market-data-service
quarkus.oidc-client.auth-server-url=http://localhost:8180/realms/quarkus
quarkus.oidc-client.client-id=quarkus-app
quarkus.oidc-client.credentials.secret=secret
quarkus.oidc-client.grant.type=client
```

### `market-data-service` (`application.properties`)

```properties
quarkus.http.port=8082
quarkus.keycloak.devservices.port=8180
```

Jangan menambahkan `quarkus.oidc.auth-server-url` atau `quarkus.keycloak.devservices.enabled=false`, karena keduanya mematikan Dev Services.

---

## Menjalankan

Urutan start penting. Jalankan `market-data-service` lebih dulu karena Keycloak hidup di sana.

**Terminal A:**

```powershell
cd market-data-service
quarkus dev
```

Tunggu `Listening on: http://localhost:8082`, lalu pastikan Keycloak di port 8180:

```powershell
docker ps
netstat -ano | findstr ":8180 :8082"
```

**Terminal B:**

```powershell
cd portfolio-service
quarkus dev
```

Log harus menampilkan `Admin user 'admin' created`.

> Dev mode memakai database in-memory dengan `drop-and-create`. Setiap restart menghapus semua user yang didaftarkan lewat endpoint.

---

## Endpoint

### `portfolio-service` (http://localhost:8081)

| Method | Path | Akses | Keterangan |
|---|---|---|---|
| POST | `/api/auth/register` | Publik | Daftar user (409 jika sudah ada, 400 jika password lemah) |
| POST | `/api/auth/login` | Publik | Mengembalikan `accessToken` |
| GET | `/api/holdings` | Terautentikasi | Daftar holding |
| GET | `/api/portfolios/{name}/valuation` | Terautentikasi | Nilai portfolio (memanggil `market-data-service`) |
| GET | `/api/trading/portfolio/{id}` | `TRADER`, `PORTFOLIO_MANAGER` | Detail portfolio |
| POST | `/api/trading/trade` | `TRADER`, `PORTFOLIO_MANAGER` | Eksekusi BUY/SELL |
| GET | `/api/trading/risk/metrics` | `RISK_OFFICER` | Metrik risiko |
| POST | `/api/admin/users` | `ADMIN` | Membuat user dengan role tertentu |
| `/api/trading/admin/config` | | `ADMIN` | Konfigurasi sistem |

### `market-data-service` (http://localhost:8082)

| Method | Path | Akses | Keterangan |
|---|---|---|---|
| GET | `/api/prices/{symbol}` | Token Keycloak | Harga saham |

### Body request

```json
// POST /api/auth/register dan /api/auth/login
{ "username": "trader1", "password": "S3cure!pass" }

// POST /api/trading/trade
{ "portfolioId": 1, "symbol": "AAPL", "quantity": 10, "side": "BUY", "price": 180.00 }

// POST /api/admin/users
{ "username": "risk1", "password": "R1sk!officer99", "roles": ["RISK_OFFICER"] }
```

`side` harus `BUY` atau `SELL`.

---

## Pengujian manual (PowerShell)

Tempel sekali per terminal:

```powershell
function Call($method, $uri, $body = $null, $token = $null) {
  $h = @{}
  if ($token) { $h["Authorization"] = "Bearer $token" }
  try {
    $r = Invoke-WebRequest -Method $method -Uri $uri -Headers $h -ContentType "application/json" -Body $body -UseBasicParsing
    "HTTP $([int]$r.StatusCode)"; $r.Content
  } catch {
    "HTTP $([int]$_.Exception.Response.StatusCode)"; $_.ErrorDetails.Message
  }
}
$P = "http://localhost:8081"
$u = '{"username":"trader1","password":"S3cure!pass"}'
```

### 16.1 Autentikasi

```powershell
Call POST "$P/api/auth/register" $u                                                  # sukses
Call POST "$P/api/auth/register" $u                                                  # 409
Call POST "$P/api/auth/register" '{"username":"weak1","password":"password123"}'    # 400 WEAK_PASSWORD

$TOKEN = (Invoke-RestMethod -Method Post -Uri "$P/api/auth/login" -ContentType "application/json" -Body $u).accessToken

Call GET "$P/api/trading/portfolio/1"                  # 401 tanpa token
Call GET "$P/api/trading/portfolio/1" $null $TOKEN     # 200 dengan token
```

Uji lockout paling akhir (mengunci `trader1`):

```powershell
$bad = '{"username":"trader1","password":"salah-salah"}'
1..5 | ForEach-Object { Call POST "$P/api/auth/login" $bad }
Call POST "$P/api/auth/login" $u        # tetap ditolak
```

### 16.2 Trading dan role

```powershell
$trade = '{"portfolioId":1,"symbol":"AAPL","quantity":10,"side":"BUY","price":180.00}'
Call POST "$P/api/trading/trade" $trade $TOKEN     # 200, totalCost 1800
Call GET  "$P/api/holdings" $null $TOKEN           # satu baris AAPL: quantity 60, averagePrice 173.67

$adm = '{"username":"admin","password":"<password-admin-anda>"}'
$ADMIN = (Invoke-RestMethod -Method Post -Uri "$P/api/auth/login" -ContentType "application/json" -Body $adm).accessToken

Call POST "$P/api/admin/users" '{"username":"risk1","password":"R1sk!officer99","roles":["RISK_OFFICER"]}' $ADMIN

$RISK = (Invoke-RestMethod -Method Post -Uri "$P/api/auth/login" -ContentType "application/json" -Body '{"username":"risk1","password":"R1sk!officer99"}').accessToken
Call GET "$P/api/trading/risk/metrics" $null $RISK     # 200
Call GET "$P/api/trading/risk/metrics" $null $TOKEN    # 403
```

### 16.3 OAuth 2.0

```powershell
$KC = (curl.exe -s -X POST http://localhost:8180/realms/quarkus/protocol/openid-connect/token `
  -d "client_id=quarkus-app" -d "client_secret=secret" -d "grant_type=client_credentials" | ConvertFrom-Json).access_token

curl.exe -i http://localhost:8082/api/prices/AAPL                                  # 401
curl.exe -i http://localhost:8082/api/prices/AAPL -H "Authorization: Bearer $KC"   # 200

Call GET "$P/api/portfolios/growth/valuation" $null $TOKEN                         # 200, totalValue bukan 0
```

### Hasil yang diharapkan

| Pengujian | Hasil |
|---|---|
| Register ulang `trader1` | 409 |
| Password `password123` | 400 `WEAK_PASSWORD` |
| Endpoint terproteksi tanpa token | 401 |
| Beli 10 AAPL @180.00 | `totalCost` 1800 |
| Holdings AAPL setelah beli | 60 saham, harga rata-rata 173.67 |
| `risk1` ke `/risk/metrics` | 200 |
| `trader1` ke `/risk/metrics` | 403 |
| `market-data-service` tanpa token | 401 |
| Valuation `growth` (tanpa pembelian) | `totalCost` 15242.00, `totalValue` 17036.50 |

---

## Tes otomatis

Matikan kedua service terlebih dulu agar port tidak bentrok.

```powershell
cd portfolio-service
.\mvnw.cmd test

cd ..\market-data-service
.\mvnw.cmd test
```

`TradingResourceTest` berisi tiga tes: 200 (role cocok), 403 (role salah), 401 (tanpa login). Tes lama dari Session 13 dan 14 memakai `@TestSecurity(user = "test")` karena path policy.

---

## Data seed

Portfolio `growth`:

| Symbol | Quantity | Average price |
|---|---|---|
| AAPL | 50 | 172.40 |
| MSFT | 20 | 331.10 |

---

## Catatan dan masalah yang ditemui

- **Holding tergandakan setelah BUY, dan valuation 0.** Query `portfolio.name = ?1 or portfolioName = ?1` memicu inner join ke tabel portfolio, sehingga baris seed (kolom `portfolio` kosong) tersaring. Diperbaiki dengan mencari lewat `portfolioName` saja, di `TradingService` dan `Holding.findByPortfolio`.
- **Keycloak berjalan di port acak, bukan 8180.** Terjadi karena container lama dipakai ulang atau properti tidak terbaca. Solusi: hapus container (`docker rm -f <id>`) lalu start ulang `market-data-service`.
- **Docker `read-only file system`.** Diperbaiki dengan restart Docker Desktop dan `wsl --shutdown`.
- **Port 8081 atau 8080 sudah dipakai.** Hentikan proses lama (`netstat -ano | findstr ":8081"`, lalu `taskkill /PID <pid> /F`).
- **Perintah `curl` bergaya bash tidak jalan di PowerShell.** Gunakan `Invoke-RestMethod`, atau `curl.exe` dengan tanda kutip yang di-escape.
- Jika `market-data-service` direstart, Keycloak dibuat ulang, jadi `portfolio-service` juga harus direstart dan `trader1` didaftarkan ulang.

---

## Keamanan

- Jangan commit password admin, private key JWT, atau token ke repositori.
- Password admin produksi diambil dari environment variable `TRADING_ADMIN_PASSWORD`.
- Konfigurasi `secret` untuk Keycloak di atas hanya default Dev Services, bukan untuk produksi.
