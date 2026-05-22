import { useState } from "react";
import { ModifyIcon, TrashIcon } from "../icons";
import type { Doctor } from "../../types/doctor";

/*
<td className="px-5 py-3 align-top text-sm font-semibold text-gray-900">
                  <div className="flex flex-wrap gap-2">
                    {doctor.specializations.map((spec, index) => (
                      <span key={`${doctor.id}-${spec}-${index}`} className="basic-label inline-flex whitespace-nowrap">
                        {spec}
                      </span>
                    ))}
                  </div>
                </td> */
const DoctorsTable = ({ data, onEdit, onDelete }: { data: Doctor[]; onEdit: (doctor: Doctor) => void; onDelete: (id: number) => void }) => {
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
              <th className="w-[16%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Full name</th>
              <th className="w-[16%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Address</th>
              <th className="w-[16%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Contact</th>
              <th className="w-[42%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Specializations</th>
              <th className="w-[10%] px-5 py-3 uppercase text-gray-700 text-md text-bold">Actions</th>
            </tr>
          </thead>

          <tbody>
            {paginatedData.map((doctor) => (
              <tr key={doctor.id} className="border-b border-gray-100 transition hover:bg-gray-50">
                <td className="px-5 py-3 align-top text-sm font-semibold text-gray-900">
                  <div className={["w-2 h-2 rounded-full mr-2 float-left mt-2", doctor.isActive ? "bg-green-500" : "bg-red-500"].join(" ")}></div> {doctor.fullName}
                </td>
                <td className="px-5 py-3 align-top text-sm text-gray-700 break-words">{doctor.address}</td>
                <td className="px-5 py-3 align-top text-sm font-semibold text-gray-900 grid items-center break-words">
                  <span>+3851234569876</span> <span className="text-gray-500 text-xs">fejk@mail.com</span>
                </td>
                <td className="px-5 py-3 align-top text-sm font-semibold text-gray-900">
                  <span className="basic-label inline-flex whitespace-nowrap">
                    {doctor.specialization.name}
                  </span>
                </td>
                <td className="px-5 py-3 align-top text-sm">
                  <div className="flex gap-2 justify-start">
                    <div className="cursor-pointer rounded p-1 transition hover:bg-blue-200" onClick={() => onEdit(doctor)}>
                      <ModifyIcon />
                    </div>
                    <div className="cursor-pointer rounded p-1 transition hover:bg-red-200" onClick={() => onDelete(doctor.id)}>
                      <TrashIcon />
                    </div>
                  </div>
                </td>
              </tr>
            ))}

            {emptyRows > 0 &&
              Array.from({ length: emptyRows }).map((_, index) => (
                <tr key={`empty-${index}`} className="border-b border-gray-100 ">
                  <td colSpan={5} className="px-5 py-3 text-sm text-bold text-gray-500 text-center">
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

export default DoctorsTable;
