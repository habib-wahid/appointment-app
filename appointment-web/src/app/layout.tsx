import type { Metadata, Viewport } from "next";
import { Hind_Siliguri, Inter, Space_Grotesk } from "next/font/google";
import "./globals.css";

const inter = Inter({ variable: "--font-inter", subsets: ["latin"] });

const spaceGrotesk = Space_Grotesk({
  variable: "--font-space-grotesk",
  subsets: ["latin"],
  weight: ["500", "600", "700"],
});

const hindSiliguri = Hind_Siliguri({
  variable: "--font-hind-siliguri",
  subsets: ["bengali", "latin"],
  weight: ["400", "500", "600", "700"],
  preload: false, // only Bangla pages need it; avoid preloading on English pages
});

export const metadata: Metadata = {
  title: "[SALON NAME]",
  description: "Book your visit online",
};

export const viewport: Viewport = {
  themeColor: "#16181B",
};

// Becomes app/[lang]/layout.tsx when i18n routing lands (backlog W0.2).
export default function RootLayout({ children }: LayoutProps<"/">) {
  return (
    <html
      lang="en"
      className={`${inter.variable} ${spaceGrotesk.variable} ${hindSiliguri.variable} h-full antialiased`}
    >
      <body className="min-h-full flex flex-col">{children}</body>
    </html>
  );
}
