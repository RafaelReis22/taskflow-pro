import type { Metadata, Viewport } from "next";
import { IBM_Plex_Sans } from "next/font/google";
import Script from "next/script";
import { Toaster } from "sonner";
import { Providers } from "@/components/layout/Providers";
import { CookieConsent } from "@/components/ui/CookieConsent";
import "@/styles/globals.css";

// Nota: não há script inline de pré-hidratação para o tema (evita flash de
// tema errado) porque o nonce de CSP é gerado por requisição no middleware,
// mas esta página é estaticamente otimizada — o nonce embutido no HTML
// ficaria congelado do build e nunca bateria com o header CSP real,
// bloqueando o script. O ThemeProvider aplica a classe no mount (leve
// flash aceitável) em vez disso.

// IBM Plex Sans: legível em tamanhos pequenos (cartões, etiquetas de prazo)
// e com cara de ferramenta de trabalho, sem o ar genérico da Inter.
const plexSans = IBM_Plex_Sans({
  subsets: ["latin"],
  weight: ["400", "500", "600", "700"],
  display: "swap",
  variable: "--font-plex",
});

export const metadata: Metadata = {
  title: {
    default: "TaskFlow Pro — Gestão de Projetos Moderna",
    template: "%s | TaskFlow Pro",
  },
  description:
    "Plataforma SaaS de gerenciamento de projetos para equipes modernas. Kanban, colaboração em tempo real, automações, relatórios e segurança enterprise. Comece grátis.",
  keywords: [
    "gestão de projetos",
    "kanban",
    "saas",
    "gerenciamento de tarefas",
    "colaboração em equipe",
    "lgpd",
  ],
  authors: [{ name: "TaskFlow Pro" }],
  creator: "TaskFlow Pro",
  metadataBase: new URL("https://taskflowpro.com.br"),
  openGraph: {
    type: "website",
    locale: "pt_BR",
    siteName: "TaskFlow Pro",
    title: "TaskFlow Pro — Gestão de Projetos Moderna",
    description:
      "Plataforma SaaS de gerenciamento de projetos com Kanban, notificações em tempo real, webhooks e conformidade LGPD.",
  },
  twitter: {
    card: "summary_large_image",
    title: "TaskFlow Pro — Gestão de Projetos Moderna",
    description: "Plataforma SaaS de gestão de projetos para equipes modernas.",
  },
  robots: {
    index: true,
    follow: true,
    googleBot: { index: true, follow: true },
  },
};

export const viewport: Viewport = {
  themeColor: "#0f172a",
  width: "device-width",
  initialScale: 1,
};

export default function RootLayout({
  children,
}: {
  children: React.ReactNode;
}) {
  return (
    <html lang="pt-BR" className={plexSans.variable} suppressHydrationWarning>
      <body className="min-h-screen bg-background text-foreground antialiased">
        <Providers>
          {children}
          <Toaster richColors position="top-right" />
        </Providers>
        <CookieConsent />
        {process.env.NEXT_PUBLIC_PLAUSIBLE_DOMAIN && (
          <Script
            defer
            data-domain={process.env.NEXT_PUBLIC_PLAUSIBLE_DOMAIN}
            src="https://plausible.io/js/script.outbound-links.js"
            strategy="afterInteractive"
          />
        )}
        <Script id="tawk-to" strategy="lazyOnload">{`
          var Tawk_API=Tawk_API||{}, Tawk_LoadStart=new Date();
          (function(){
            var s1=document.createElement("script"),s0=document.getElementsByTagName("script")[0];
            s1.async=true;
            s1.src='https://embed.tawk.to/' + (window.__TAWK_PROPERTY_ID || 'default') + '/default';
            s1.charset='UTF-8';
            s1.setAttribute('crossorigin','*');
            s0.parentNode.insertBefore(s1,s0);
          })();
        `}</Script>
      </body>
    </html>
  );
}
