// @vitest-environment jsdom
import { cleanup, fireEvent, render, screen } from "@testing-library/react";
import { afterEach, expect, it, vi } from "vitest";
import { StrictMode } from "react";
import { AuthStartup } from "./AuthStartup";
import type { AuthSnapshot } from "./keycloakClient";
afterEach(cleanup);

it("shows a retry action after initialization fails without mounting protected content", async () => {
  let reject!: (error: Error) => void;
  const initialization = new Promise<AuthSnapshot>((_resolve, fail) => { reject = fail; });
  const children = vi.fn(() => <p>Protected content</p>);
  const retry = vi.fn();
  render(<StrictMode><AuthStartup initialization={initialization} onRetry={retry}>{children}</AuthStartup></StrictMode>);
  expect(screen.getByRole("status").textContent).toContain("Connecting");
  reject(new Error("Identity provider offline"));
  expect((await screen.findByRole("alert")).textContent).toContain("Could not connect");
  expect(children).not.toHaveBeenCalled();
  fireEvent.click(screen.getByRole("button", { name: "Try again" }));
  expect(retry).toHaveBeenCalledOnce();
});

it("renders the application after authentication initializes", async () => {
  const auth: AuthSnapshot = { isConfigured: true, isAuthenticated: true, isAdmin: true, isAgent: false, token: "test-token", userName: "Test admin" };
  render(<AuthStartup initialization={Promise.resolve(auth)} onRetry={vi.fn()}>{(snapshot) => <p>{snapshot.userName}</p>}</AuthStartup>);
  expect(await screen.findByText("Test admin")).toBeTruthy();
});
