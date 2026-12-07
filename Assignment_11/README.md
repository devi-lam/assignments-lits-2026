# Assignment 11 - Java Trading System

README ini menjelaskan cara mengompilasi dan menjalankan proyek dari folder
`Assignment_11`.

## Persyaratan

- Java JDK 8 atau lebih baru.
- Terminal PowerShell atau Command Prompt.
- Perintah `javac` dan `java` tersedia pada `PATH`.

Periksa Java dengan:

```powershell
java -version
javac -version
```
## Menjalankan Multi-Threaded Trading System

Masuk ke folder Assignment 11:

```powershell
cd D:\assignments-lits-2026\Assignment_11
```

Kompilasi:

```powershell
javac MultiThreaded_Trading_System\MultiThreaded_Trading_System.java
```

Jalankan:

```powershell
java -cp . MultiThreaded_Trading_System.MultiThreaded_Trading_System
```

Program membuat sistem trading, membeli 10 saham AAPL dengan harga `$150`,
menampilkan nilai portfolio, lalu menghentikan seluruh thread pool.

## Tahapan Sistem Multi-Thread

1. `ConcurrentHashMap` menyimpan posisi saham tanpa sinkronisasi manual.
2. `ReentrantReadWriteLock` menjaga konsistensi pembaruan dan pembacaan.
3. `AtomicReference` menyimpan nilai total portfolio secara atomik.
4. Single-thread executor memproses pembaruan harga secara berurutan.
5. Fixed thread pool lima worker memproses transaksi secara paralel.
6. `shutdown()` menghentikan executor dan menunggu thread selesai.

## Menjalankan Trading XML Processor

Masuk ke folder proyek:

```powershell
cd D:\assignments-lits-2026\Assignment_11
```

Kompilasi source ber-package:

```powershell
javac Trading_XML_Processor\Trading_XML_Processor.java
```

Jalankan demo:

```powershell
java -cp . Trading_XML_Processor.TradingXMLDemo
```

Contoh proses yang dijalankan:

1. Membuat file `trading_data.xml`.
2. Membaca data menggunakan DOM parser.
3. Membaca ulang data menggunakan SAX parser.
4. Membaca data menggunakan StAX parser.
5. Menulis portfolio ke `output_trading_data.xml`.
6. Membandingkan waktu eksekusi ketiga parser.

Untuk menjalankan versi package default:

```powershell
javac TradingXMLProcessor.java
java TradingXMLDemo
```

## Membersihkan File Hasil Demo

Demo XML dapat membuat file berikut:

```text
trading_data.xml
output_trading_data.xml
```

Hapus dengan PowerShell:

```powershell
Remove-Item trading_data.xml, output_trading_data.xml -Force -ErrorAction SilentlyContinue
```
