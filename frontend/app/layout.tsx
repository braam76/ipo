import './style.css';

export const metadata = { title: 'Reservio — Учёт расхода' };

export default function Layout({ children }: { children: React.ReactNode }) {
  return <html lang="ru"><body>{children}</body></html>;
}
