/**
 * Single source of truth for all AIRRS support & emergency hotlines.
 * Groups: "police" | "online" | "legal-wellbeing" | "local"
 */

export const HOTLINE_GROUPS = [
  { id: "police", label: "National & Police Hotlines" },
  { id: "online", label: "Online & Cybercrime Support" },
  { id: "legal-wellbeing", label: "Legal & Wellbeing Support" },
  { id: "local", label: "Campus & Barangay Support" }
];

export const HOTLINES = [
  {
    id: "hotline-911",
    name: "National Emergency Hotline",
    numbers: ["911"],
    hours: "24/7 Emergency Dispatch",
    group: "police",
    scope: "Nationwide Immediate Danger",
    bannerLabel: "Immediate danger: call",
    description: "For active threats, ongoing physical assault, or urgent medical and police response."
  },
  {
    id: "hotline-pnp-177",
    name: "PNP Women and Children Protection Center",
    numbers: ["177"],
    hours: "24/7 Hotline",
    group: "police",
    scope: "Philippine National Police",
    bannerLabel: "PNP Hotline",
    description: "Dedicated PNP hotline for gender-based violence, harassment, and child protection concerns."
  },
  {
    id: "hotline-aleng-pulis",
    name: "Aleng Pulis Hotline",
    numbers: ["0919 777 7377"],
    hours: "24/7 Call & SMS",
    group: "police",
    scope: "PNP WCPC Direct Desk",
    bannerLabel: "Aleng Pulis",
    description: "Direct assistance and guidance for women and survivors of street or domestic harassment."
  },
  {
    id: "hotline-pnp-acg",
    name: "PNP Anti-Cybercrime Group (ACG)",
    numbers: ["(02) 8723-0401 loc. 7491", "0998 598 8116"],
    hours: "24/7 Cyber Desk",
    group: "online",
    scope: "Online Harassment & Cybercrime",
    description: "Specialized cybercrime unit for online sexual harassment, doxxing, non-consensual media sharing, and cyberstalking."
  },
  {
    id: "hotline-ncmh",
    name: "NCMH Crisis Hotline",
    numbers: ["1553", "0917 899 8727"],
    hours: "24/7 Free & Confidential",
    group: "legal-wellbeing",
    scope: "Mental Health & Psychosocial Support",
    description: "Free, confidential 24/7 emotional support and crisis counseling from the National Center for Mental Health."
  },
  {
    id: "hotline-pao",
    name: "Public Attorney's Office (PAO)",
    numbers: ["(02) 8929-9436", "0919 262 5190"],
    hours: "Mon–Fri · Legal Counseling",
    group: "legal-wellbeing",
    scope: "Free Legal Assistance",
    description: "Free legal counseling, protection order guidance, and Safe Spaces Act (RA 11313) representation."
  },
  {
    id: "hotline-bsu-security",
    name: "BSU Alangilan Campus Security Office",
    numbers: ["(043) 425-0139 loc. 2100"],
    hours: "24/7 Campus Duty",
    group: "local",
    scope: "Campus Gates & Walkways",
    description: "Immediate campus patrol dispatch, gate assistance, and campus lighting or hazard checks."
  },
  {
    id: "hotline-gad",
    name: "BSU Gender and Development (GAD) Office",
    numbers: ["(043) 425-0139 loc. 2240"],
    hours: "Mon–Fri · 8:00 AM – 5:00 PM",
    group: "local",
    scope: "Campus Safe Spaces & Counseling",
    description: "Confidential Safe Spaces Act guidance, psychosocial referrals, and formal CODI intake."
  },
  {
    id: "hotline-vaw",
    name: "Barangay Alangilan VAW Desk",
    numbers: ["(043) 425-0812"],
    hours: "Daily Desk Hours",
    group: "local",
    scope: "Barangay Perimeter & Commercial Strip",
    description: "Community protection orders, local street lighting escalation, and barangay tanod coordination."
  }
];

export const PRIMARY_EMERGENCY_HOTLINE = HOTLINES.find((h) => h.id === "hotline-911") || HOTLINES[0];

export const EMERGENCY_BANNER_HOTLINES = HOTLINES.filter((h) => Boolean(h.bannerLabel));

export function toTelHref(raw) {
  return `tel:${String(raw || "").split("loc.")[0].replace(/[^0-9+]/g, "")}`;
}
