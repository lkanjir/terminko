import { useState } from "react";
import { EyeIcon } from "../icons";

type CallsTableProps = {
  id: number;
  phoneNumber: string;
  timestamp: string;
  duration: number;
  details: string;
};

function getDurationFormat(data: number) {
  const mins = Math.floor(data / 60);
  const sec = data % 60;
  const duration = mins === 0 ? `${sec}sec` : `${mins}min ${sec}sec`;

  return duration;
}

function formatTimestamp(timestamp: string) {
  const date = new Date(timestamp);
  const today = new Date();

  const isToday = date.getDate() === today.getDate() && date.getMonth() === today.getMonth() && date.getFullYear() === today.getFullYear();

  const time = date.toLocaleTimeString("hr-HR", {
    hour: "2-digit",
    minute: "2-digit",
  });

  if (isToday) {
    return `Today, ${time}`;
  }

  return `${date.toLocaleDateString("hr-HR")}, ${time}`;
}

const CallsTable = ({ data }: { data: CallsTableProps[] }) => {
  const [currentPage, setCurrentPage] = useState(1);

  const itemsPerPage = 5;
  const totalPages = Math.ceil(data.length / itemsPerPage);
  const pageNumbers = Array.from({ length: totalPages }, (_, i) => i + 1);

  const startIndex = (currentPage - 1) * itemsPerPage;
  const endIndex = startIndex + itemsPerPage;
  const paginatedData = data.slice(startIndex, endIndex);

  const emptyRows = itemsPerPage - paginatedData.length;

  return (
    <div className="overflow-hidden rounded-xl shadow-lg bg-white">
      <div className="overflow-x-auto">
        <table className="w-full min-w-[980px] table-fixed border-collapse">
          <thead>
            <tr className="border-b border-gray-100 text-left">
              <th className="w-[16%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Phone number</th>
              <th className="w-[16%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Timestamp</th>
              <th className="w-[16%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Duration</th>
              <th className="w-[42%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Details</th>
              <th className="w-[10%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Actions</th>
            </tr>
          </thead>

          <tbody>
            {paginatedData.map((call) => (
              <tr key={call.id} className="border-b border-gray-100 transition hover:bg-gray-50">
                <td className="px-5 py-3 align-top text-sm font-semibold text-gray-900">{call.phoneNumber}</td>
                <td className="px-5 py-3 align-top text-sm text-gray-700 break-words">{formatTimestamp(call.timestamp)}</td>
                <td className="px-5 py-3 align-top text-sm text-gray-900 break-words">{getDurationFormat(call.duration)}</td>
                <td className="px-5 py-3 align-top text-sm text-gray-900">{call.details}</td>
                <td className="px-5 py-3 align-top text-sm flex justify-center">
                  <div className="cursor-pointer rounded p-1 transition hover:bg-blue-200">
                    <EyeIcon color="#1D4ED8" />
                  </div>
                </td>
              </tr>
            ))}

            {emptyRows > 0 &&
              Array.from({ length: emptyRows }).map((_, index) => (
                <tr key={`empty-${index}`} className="border-b border-gray-100 ">
                  <td colSpan={5} className="px-5 py-3 text-sm text-bold text-gray-500 text-center">
                    <div className="rounded p-1 select-none">
                      <div className="h-[24px]"></div>
                    </div>
                  </td>
                </tr>
              ))}
          </tbody>
          <tfoot>
            <tr className="border-t border-gray-100 bg-gray-50">
              <td colSpan={2} className="px-5 py-3 text-sm text-gray-600">
                <p>
                  Shown {startIndex + 1}-{Math.min(endIndex, data.length)} of {data.length}
                </p>
              </td>
              <td colSpan={3} className="px-5 py-3">
                <div className="flex justify-end gap-2 text-sm">
                  <button className="cursor-pointer rounded border border-gray-200 px-3 py-1 text-gray-700 transition hover:bg-gray-100" onClick={() => setCurrentPage(Math.max(currentPage - 1, 1))}>
                    Previous
                  </button>
                  {pageNumbers.map((page) => (
                    <button
                      key={page}
                      onClick={() => setCurrentPage(page)}
                      className={[
                        "cursor-pointer rounded border px-3 py-1 transition",
                        currentPage === page ? "border-gray-800 bg-gray-800 text-white" : "border-gray-200 text-gray-700 hover:bg-gray-100",
                      ].join(" ")}
                    >
                      {page}
                    </button>
                  ))}
                  <button
                    className="cursor-pointer rounded border border-gray-200 px-3 py-1 text-gray-700 transition hover:bg-gray-100"
                    onClick={() => setCurrentPage(Math.min(currentPage + 1, totalPages))}
                  >
                    Next
                  </button>
                </div>
              </td>
            </tr>
          </tfoot>
        </table>
      </div>
    </div>
  );
};

export default CallsTable;
