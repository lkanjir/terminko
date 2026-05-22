import type React from "react";

type DashboardPageHeaderProps = {
  title: string;
  description?: string;
  action?: React.ReactNode;
};

const DashboardPageHeader = ({ title, description, action }: DashboardPageHeaderProps) => {
  return (
    <div className="page-header">
      <h1 className="text-3xl font-semibold text-slate-900">{title}</h1>
      {description ? (
        <div className="flex justify-between gap-2 items-start">
          <p className="mt-3 text-slate-600">{description}</p>
          {action}
        </div>
      ) : null}
    </div>
  );
};

export default DashboardPageHeader;
