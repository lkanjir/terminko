import type React from "react";
import BaseCard from "./BaseCard";

export type DashboardCardItem = {
  title: string;
  value: string | number;
  icon: React.ReactNode;
  colorBg: string;
};

type DashboardCardsSectionProps = {
  cards: DashboardCardItem[];
};

const DashboardCardsSection = ({ cards }: DashboardCardsSectionProps) => {
  return (
    <div className={["grid gap-4 grid-cols-1 sm:grid-cols-2", cards.length === 4 ? "xl:grid-cols-4" : "xl:grid-cols-3"].join(" ")}>
      {cards.map((card, index) => (
        <BaseCard key={index} title={card.title} value={card.value} icon={card.icon} colorBg={card.colorBg} />
      ))}
    </div>
  );
};

export default DashboardCardsSection;
