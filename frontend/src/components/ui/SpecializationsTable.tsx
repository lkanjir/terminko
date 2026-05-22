import { useState } from "react";
import { ModifyIcon, TrashIcon } from "../icons";
import type { Specialization } from "../../types/specialization";

/*type SpecializationTableProps = {
  id: number;
  name: string;
  description: string;
  doctorsCount: number;
};*/

const SpecializationsTable = ({ data, onEdit, onDelete }: { data: Specialization[]; onEdit: (specialization: Specialization) => void; onDelete: (id: number) => void }) => {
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
        <table className="w-full min-w-[800px] border-collapse">
          <thead>
            <tr className="border-b border-gray-100 text-left">
              <th className="px-5 py-3 uppercase text-gray-700 text-md text-bold">Specialization</th>
              <th className="px-5 py-3 uppercase text-gray-700 text-md text-bold">Description</th>
              <th className="px-5 py-3 uppercase text-gray-700 text-md text-bold">Number of Doctors</th>
              <th className="px-5 py-3 uppercase text-gray-700 text-md text-bold">Actions</th>
            </tr>
          </thead>

          <tbody>
            {paginatedData.map((specialization) => (
              <tr key={specialization.id} className="border-b border-gray-100 transition hover:bg-gray-50">
                <td className="px-5 py-3 text-sm font-semibold text-gray-900">{specialization.name}</td>
                <td className="px-5 py-3 text-sm text-gray-700">{specialization.description}</td>
                <td className="px-5 py-3 text-sm font-semibold text-gray-900">{specialization.doctorsCount}</td>
                <td className="px-5 py-3 text-sm">
                  <div className="flex gap-2">
                    <div className="cursor-pointer rounded p-1 transition hover:bg-blue-200" onClick={() => onEdit(specialization)}>
                      <ModifyIcon />
                    </div>
                    <div className="cursor-pointer rounded p-1 transition hover:bg-red-200" onClick={() => onDelete(specialization.id)}>
                      <TrashIcon />
                    </div>
                  </div>
                </td>
              </tr>
            ))}

            {emptyRows > 0 &&
              Array.from({ length: emptyRows }).map((_, index) => (
                <tr key={`empty-${index}`} className="border-b border-gray-100 ">
                  <td colSpan={4} className="px-5 py-3 text-sm text-bold text-gray-500 text-center">
                    <div className="rounded p-1 select-none">
                      <div className="h-[18px]"></div>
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
              <td colSpan={2} className="px-5 py-3">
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

export default SpecializationsTable;
