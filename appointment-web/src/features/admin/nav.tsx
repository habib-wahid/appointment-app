import { CalendarIcon, ChartIcon, SettingsIcon, type AdminNavItem } from "@/components/ui";
import type { Locale } from "@/i18n/config";

type Labels = { navToday: string; navReports: string; navSettings: string };

/** The three owner tabs from the canvas (Today · Reports · Settings). */
export function adminNavItems(lang: Locale, labels: Labels): AdminNavItem[] {
  return [
    { href: `/${lang}/admin`, label: labels.navToday, icon: <CalendarIcon /> },
    { href: `/${lang}/admin/reports`, label: labels.navReports, icon: <ChartIcon /> },
    { href: `/${lang}/admin/settings`, label: labels.navSettings, icon: <SettingsIcon />, match: "prefix" },
  ];
}
