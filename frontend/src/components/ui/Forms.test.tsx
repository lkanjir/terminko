// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { AxiosError } from "axios";
import { afterEach, expect, it, vi } from "vitest";
import DoctorsForm from "./DoctorsForms";
import SpecializationForm from "./SpecializationsForms";
afterEach(cleanup);
const rejection = Object.assign(new AxiosError("Rejected"), { response: { status: 400, data: { message: "Existing appointments prevent this change." } } });
it("keeps doctor input and displays a rejected schedule-changing doctor update", async () => {
  render(<DoctorsForm mode="create" specializationOptions={[]} onCancel={vi.fn()} onSubmit={vi.fn().mockRejectedValue(rejection)} />);
  const name = screen.getByLabelText("Full name");
  fireEvent.change(name, { target: { value: "Test doctor" } });
  fireEvent.submit(name.closest("form")!);
  expect((await screen.findByRole("alert")).textContent).toContain("Existing appointments");
  expect((name as HTMLInputElement).value).toBe("Test doctor");
});
it("displays backend conflicts without losing specialization input", async () => {
  render(<SpecializationForm mode="create" onCancel={vi.fn()} onSubmit={vi.fn().mockRejectedValue(rejection)} />);
  const name = screen.getByLabelText("Specialization");
  fireEvent.change(name, { target: { value: "Cardiology" } });
  fireEvent.submit(name.closest("form")!);
  expect((await screen.findByRole("alert")).textContent).toContain("Existing appointments");
  expect((name as HTMLInputElement).value).toBe("Cardiology");
});
