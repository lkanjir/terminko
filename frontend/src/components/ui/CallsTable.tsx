import { useState } from "react";

type CallsTableProps = {
  id: number;
  number: string;
  timestamp: boolean;
  duration: string[];
  details: string;
};

const CallsTable = ({ data }: { data: CallsTableProps[] }) => {
  const [currentPage, setCurrentPage] = useState(1);

  const itemsPerPage = 5;
  const totalPages = Math.ceil(data.length / itemsPerPage);
  const pageNumbers = Array.from({ length: totalPages }, (_, i) => i + 1);

  const startIndex = (currentPage - 1) * itemsPerPage;
  const endIndex = startIndex + itemsPerPage;
  const paginatedData = data.slice(startIndex, endIndex);

  const emptyRows = itemsPerPage - paginatedData.length;

  return <div></div>;
};

export default CallsTable;
