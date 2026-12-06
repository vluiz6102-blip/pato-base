import type { Metadata } from "next";
import "./globals.css";

export const metadata: Metadata = {
  title: "Pato-base Construções | Construção civil em Pato Branco",
  description: "Pato-base Construções. Construção civil e alvenaria em Pato Branco, Paraná. Conheça a empresa e encontre a localização.",
  metadataBase: new URL("https://pato-base.vercel.app"),
  openGraph: {
    title: "Pato-base Construções",
    description: "Construção civil em Pato Branco, PR.",
    type: "website",
    locale: "pt_BR"
  }
};

export default function RootLayout({ children }: Readonly<{ children: React.ReactNode }>) {
  return <html lang="pt-BR"><body>{children}</body></html>;
}