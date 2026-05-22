import type { ReactNode } from "react";

type InfoLabelTone = "neutral" | "success" | "info" | "warning" | "danger";

type InfoLabelProps = {
  label: string;
  icon?: ReactNode;
  tone?: InfoLabelTone;
};

const toneClassMap: Record<InfoLabelTone, string> = {
  neutral: "bg-slate-100 text-slate-700",
  success: "bg-emerald-50 text-emerald-700",
  info: "bg-blue-50 text-blue-700",
  warning: "bg-amber-50 text-amber-700",
  danger: "bg-red-50 text-red-700",
};

function InfoLabel({ label, icon, tone = "neutral" }: InfoLabelProps) {
  return (
    <span className={["inline-flex items-center gap-2 rounded-full px-3 py-1 text-sm font-medium", toneClassMap[tone]].join(" ")}>
      {icon ? <span className="grid place-items-center">{icon}</span> : null}
      <span>{label}</span>
    </span>
  );
}

export default InfoLabel;
