// Runtime validation coverage for: offline role login and branch-scoped customer search
import { afterAll, beforeAll, describe, expect, it, vi } from "vitest";
import api from "../api/axios.js";

const storage = new Map();
vi.stubGlobal("localStorage", {
  getItem: (key) => storage.get(key) || null,
  setItem: (key, value) => storage.set(key, String(value)),
  removeItem: (key) => storage.delete(key),
});

describe("offline demo API", () => {
  beforeAll(async () => {
    await api.enableMockMode();
  });

  afterAll(() => {
    api.disableMockMode();
    vi.unstubAllGlobals();
  });

  it("logs into each of the six demo roles without a backend", async () => {
    const roles = [
      "SUPER_ADMIN",
      "BRANCH_MANAGER",
      "OFFICER",
      "TELLER",
      "COMPLIANCE",
      "IT_ADMIN",
    ];

    for (const role of roles) {
      const { data } = await api.post("/auth-demo-login", { role });
      expect(data.token).toMatch(/^mock-token-/);
      expect(data.user.role).toBe(role);
      if (role === "BRANCH_MANAGER") {
        expect(data.user.permissions).not.toContain("user:manage");
        expect(data.user.permissions).not.toContain("audit:view");
      }
    }
  });

  it("limits branch-manager customer search to its assigned branch", async () => {
    const { data: login } = await api.post("/auth-demo-login", { role: "BRANCH_MANAGER" });
    storage.set("user", JSON.stringify(login.user));

    const inBranch = await api.get("/customers/search", { params: { q: "1019501030289" } });
    const outsideBranch = await api.get("/customers/search", { params: { q: "1000345678" } });

    expect(inBranch.data.customers).toHaveLength(1);
    expect(outsideBranch.data.customers).toHaveLength(0);
  });

  it("shows branch-scoped audit events to branch managers", async () => {
    const { data: login } = await api.post("/auth-demo-login", { role: "BRANCH_MANAGER" });
    storage.set("user", JSON.stringify(login.user));

    const { data: logs } = await api.get("/audit/logs");

    expect(logs.length).toBeGreaterThan(0);
    expect(logs.every((log) => log.branchCode === login.user.branchCode)).toBe(true);
  });

  it("serves the dashboard's role screens from local sample data", async () => {
    const responses = await Promise.all([
      api.get("/reports/summary"),
      api.get("/branches"),
      api.get("/users"),
      api.get("/audit/logs"),
      api.get("/cbs-users"),
      api.get("/cbs-users/stats"),
      api.get("/unlock/requests"),
      api.get("/unlock/stats"),
      api.get("/sms/messages"),
      api.get("/sms/templates"),
      api.get("/sms/stats"),
      api.get("/sms/analytics"),
      api.get("/sms/opt-outs"),
      api.get("/alerts"),
      api.get("/alerts/events"),
      api.get("/alerts/rules"),
      api.get("/alerts/stats"),
    ]);

    expect(responses).toHaveLength(17);
    expect(responses.every((response) => response.status === 200)).toBe(true);
  });
});
