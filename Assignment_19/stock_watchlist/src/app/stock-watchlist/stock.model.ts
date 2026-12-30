export interface Stock {
  symbol: string;
  name: string;
  open: number;      // harga pembukaan (acuan persentase)
  price: number;
  direction: 'up' | 'down' | 'flat'; // arah tick terakhir
  watched: boolean;
}