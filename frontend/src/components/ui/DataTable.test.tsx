// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, expect, it, vi } from "vitest";
import DataTable from "./DataTable";
afterEach(cleanup);
const columns = [{ id: "id", header: "Call", render: (row: { id: number }) => `Call ${row.id}` }];
it("renders a backend page without slicing it again and requests the previous page", () => {
  const change = vi.fn();
  render(<DataTable data={[{ id: 21 }]} columns={columns} getRowKey={(row) => row.id}
    pagination={{ page: 4, totalElements: 21, totalPages: 5, onPageChange: change }} />);
  expect(screen.getByText("Call 21")).toBeTruthy();
  expect(screen.getByText("Shown 21-21 of 21")).toBeTruthy();
  expect((screen.getByRole("button", { name: "Next" }) as HTMLButtonElement).disabled).toBe(true);
  fireEvent.click(screen.getByRole("button", { name: "Previous" }));
  expect(change).toHaveBeenCalledWith(3);
});
it("keeps local paging for complete reference lists", () => {
  render(<DataTable data={Array.from({ length: 21 }, (_, id) => ({ id: id + 1 }))} columns={columns} getRowKey={(row) => row.id} />);
  fireEvent.click(screen.getByRole("button", { name: "5" }));
  expect(screen.getByText("Call 21")).toBeTruthy();
  expect(screen.getByText("Shown 21-21 of 21")).toBeTruthy();
});
