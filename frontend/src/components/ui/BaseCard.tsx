import { SpecializationsIcon } from "../icons";

type BaseCardProps = {
  title: string;
  value: number | string;
  icon?: React.ReactNode;
  colorPrimary?: string;
  colorBg?: string;
};

const BaseCard = ({ title, value, icon, colorPrimary, colorBg }: BaseCardProps) => {
  return (
    <div className="bg-white shadow-md rounded-lg p-4 flex items-center gap-4">
      <div className="p-2 rounded-sm" style={{ backgroundColor: colorBg }}>
        {icon || <SpecializationsIcon size={32} color={colorPrimary} />}
      </div>
      <div className="grid">
        <h4 className="text-sm font-semibold text-gray-500 uppercase">{title}</h4>
        <span className="text-3xl font-bold text-gray-800">{value}</span>
      </div>
    </div>
  );
};

export default BaseCard;
