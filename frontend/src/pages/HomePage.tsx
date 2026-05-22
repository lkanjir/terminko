import { CallInIcon, MorePeopleIcon, SpecializationsIcon, TimeDecreseIcon } from "../components/icons";
import BaseCard from "../components/ui/BaseCard";

const cardData = [
  { title: "Total Doctors", value: 24, icon: <MorePeopleIcon color="#1D4ED8" />, colorBg: "#F5FBFF" },
  { title: "Specializations", value: 12, icon: <SpecializationsIcon color="#22C55E" />, colorBg: "#F0FDF4" },
  { title: "Total calls", value: 3.124, icon: <CallInIcon color="#9128e1" />, colorBg: "#e7dfed" },
  { title: "Average duration", value: "4m12s", icon: <TimeDecreseIcon color="#f54900" />, colorBg: "#ffedd4" },
];

const HomePage = () => {
  return (
    <section className="grid gap-8 px-8 items-center">
      <div className="page-header">
        <h1 className="text-3xl font-semibold text-slate-900">Admin Dashboard</h1>
      </div>

      <div className="grid grid-cols-[1fr_1fr_1fr_1fr] gap-4">
        {cardData.map((card, index) => (
          <BaseCard key={index} title={card.title} value={card.value} icon={card.icon} colorBg={card.colorBg} />
        ))}
      </div>
    </section>
  );
};

export default HomePage;
