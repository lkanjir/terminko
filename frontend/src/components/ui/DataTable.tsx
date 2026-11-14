import { useState, type Key, type ReactNode } from "react";

export type DataTableColumn<T> = {
  id: string;
  header: string;
  widthClassName?: string;
  headerClassName?: string;
  cellClassName?: string;
  render: (row: T) => ReactNode;
};

type DataTableProps<T> = {
  data: T[];
  columns: DataTableColumn<T>[];
  getRowKey: (row: T) => Key;
  itemsPerPage?: number;
  tableMinWidthClassName?: string;
  emptyRowHeightClassName?: string;
  pagination?: {
    page: number;
    totalElements: number;
    totalPages: number;
    onPageChange: (page: number) => void;
    isFetching?: boolean;
  };
};

function getNavigationButtonClassName(disabled: boolean) {
  return [
    "rounded border px-3 py-1 transition",
    disabled ? "cursor-not-allowed border-gray-100 text-gray-300" : "cursor-pointer border-gray-200 text-gray-700 hover:bg-gray-100",
  ].join(" ");
}

export default function DataTable<T>({ data, columns, getRowKey, itemsPerPage = 5, tableMinWidthClassName = "min-w-[800px]", emptyRowHeightClassName = "h-[18px]", pagination }: DataTableProps<T>) {
  const [requestedPage, setRequestedPage] = useState(1);

  const totalItems = pagination?.totalElements ?? data.length;
  const totalPages = Math.max(1, pagination?.totalPages ?? Math.ceil(data.length / itemsPerPage));
  const currentPage = pagination ? pagination.page + 1 : Math.min(requestedPage, totalPages);
  const firstPage = Math.max(1, Math.min(currentPage - 2, totalPages - 4));
  const pageNumbers = Array.from({ length: Math.min(5, totalPages) }, (_, index) => firstPage + index);
  const setPage = (page: number) => pagination ? pagination.onPageChange(page - 1) : setRequestedPage(page);

  const startIndex = (currentPage - 1) * itemsPerPage;
  const endIndex = startIndex + itemsPerPage;
  const paginatedData = pagination ? data : data.slice(startIndex, endIndex);
  const emptyRows = itemsPerPage - paginatedData.length;

  const shownFrom = data.length === 0 ? 0 : startIndex + 1;
  const shownTo = data.length === 0 ? 0 : pagination ? startIndex + data.length : Math.min(endIndex, data.length);

  return (
    <div className="overflow-hidden rounded-xl bg-white shadow-lg" aria-busy={pagination?.isFetching}>
      <div className="overflow-x-auto">
        <table className={["w-full border-collapse table-fixed", tableMinWidthClassName].join(" ")}>
          <thead>
            <tr className="border-b border-gray-100 text-left">
              {columns.map((column) => (
                <th key={column.id} className={["px-5 py-3 text-md text-bold uppercase text-gray-700", column.widthClassName, column.headerClassName].filter(Boolean).join(" ")}>
                  {column.header}
                </th>
              ))}
            </tr>
          </thead>

          <tbody>
            {paginatedData.map((row) => (
              <tr key={getRowKey(row)} className="border-b border-gray-100 transition hover:bg-gray-50">
                {columns.map((column) => (
                  <td key={column.id} className={["px-5 py-3 align-top text-sm text-gray-900", column.cellClassName].filter(Boolean).join(" ")}>
                    {column.render(row)}
                  </td>
                ))}
              </tr>
            ))}

            {emptyRows > 0 &&
              Array.from({ length: emptyRows }).map((_, index) => (
                <tr key={`empty-${index}`} className="border-b border-gray-100">
                  <td colSpan={columns.length} className="px-5 py-3 text-center text-sm text-gray-500">
                    <div className="rounded p-1 select-none">
                      <div className={emptyRowHeightClassName}></div>
                    </div>
                  </td>
                </tr>
              ))}
          </tbody>

          <tfoot>
            <tr className="border-t border-gray-100 bg-gray-50">
              <td colSpan={columns.length} className="px-5 py-3">
                <div className="flex flex-col gap-3 sm:flex-row sm:items-center sm:justify-between">
                  <p className="text-sm text-gray-600">
                    Shown {shownFrom}-{shownTo} of {totalItems}
                  </p>

                  <div className="flex justify-end gap-2 text-sm">
                    <button type="button" className={getNavigationButtonClassName(currentPage === 1)} onClick={() => setPage(Math.max(currentPage - 1, 1))} disabled={currentPage === 1 || pagination?.isFetching}>
                      Previous
                    </button>

                    {pageNumbers.map((page) => (
                      <button
                        key={page}
                        type="button"
                        onClick={() => setPage(page)}
                        disabled={pagination?.isFetching}
                        className={[
                          "cursor-pointer rounded border px-3 py-1 transition",
                          currentPage === page ? "border-gray-800 bg-gray-800 text-white" : "border-gray-200 text-gray-700 hover:bg-gray-100",
                        ].join(" ")}
                      >
                        {page}
                      </button>
                    ))}

                    <button
                      type="button"
                      className={getNavigationButtonClassName(currentPage === totalPages)}
                      onClick={() => setPage(Math.min(currentPage + 1, totalPages))}
                      disabled={currentPage === totalPages || pagination?.isFetching}
                    >
                      Next
                    </button>
                  </div>
                </div>
              </td>
            </tr>
          </tfoot>
        </table>
      </div>
    </div>
  );
}
