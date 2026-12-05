import { AxiosError } from "axios";
import { BUNNA_BRANCHES } from "../data/branchData.js";

const BANK_WIDE_ROLES = new Set(["SUPER_ADMIN", "COMPLIANCE", "IT_ADMIN"]);
const DEMO_USERS_BY_ROLE = {
  SUPER_ADMIN: "demo.supervisor",
  BRANCH_MANAGER: "demo.manager",
  OFFICER: "demo.officer",
  TELLER: "demo.teller",
  COMPLIANCE: "demo.compliance",
  IT_ADMIN: "demo.it",
};
const ROLE_LABELS = {
  SUPER_ADMIN: "Super Administrator",
  BRANCH_MANAGER: "Branch Manager",
  OFFICER: "Customer Service Officer",
  TELLER: "Teller",
  COMPLIANCE: "Compliance & Audit",
  IT_ADMIN: "IT Administrator",
};
const ROLE_PERMISSIONS = {
  SUPER_ADMIN: [
    "customer:view", "customer:view_sensitive", "account:unlock:request", "account:unlock:approve",
    "account:unlock:view", "cbs:user:view", "cbs:user:unlock", "cbs:user:manage", "erp:password:reset",
    "sms:send", "sms:approve_bulk", "sms:view", "alert:view", "alert:manage",
    "report:view", "report:export", "user:manage", "role:assign", "audit:view",
    "branch:manage", "system:configure",
  ],
  BRANCH_MANAGER: [
    "customer:view", "customer:view_sensitive", "account:unlock:request", "account:unlock:approve",
    "account:unlock:view", "cbs:user:view", "cbs:user:unlock", "cbs:user:manage", "erp:password:reset",
    "sms:send", "sms:approve_bulk", "sms:view", "alert:view", "alert:manage",
    "report:view", "report:export",
  ],
  OFFICER: [
    "customer:view", "customer:view_sensitive", "account:unlock:request", "account:unlock:view",
    "cbs:user:view", "cbs:user:unlock",
    "sms:send", "sms:view", "alert:view", "report:view",
  ],
  TELLER: [
    "customer:view", "account:unlock:request", "account:unlock:view",
    "cbs:user:view", "cbs:user:unlock",
    "sms:view", "alert:view", "report:view",
  ],
  COMPLIANCE: [
    "customer:view", "customer:view_sensitive", "account:unlock:approve", "account:unlock:view",
    "cbs:user:view", "sms:view", "sms:approve_bulk", "alert:view", "alert:manage",
    "report:view", "report:export", "audit:view",
  ],
  IT_ADMIN: [
    "customer:view", "customer:view_sensitive", "account:unlock:request", "account:unlock:approve",
    "account:unlock:view", "cbs:user:view", "cbs:user:unlock", "cbs:user:manage",
    "erp:password:reset", "sms:send", "sms:approve_bulk", "sms:view",
    "alert:view", "alert:manage", "report:view", "report:export",
    "user:manage", "role:assign", "audit:view", "branch:manage", "system:configure",
  ],
};
const PASSWORDS = {
  admin: "Admin@123",
  manager: "Manager@123",
  officer: "Officer@123",
  teller: "Teller@123",
  compliance: "Compliance@123",
  itadmin: "Itadmin@123",
  "demo.supervisor": "Demo@123",
  "demo.manager": "Demo@123",
  "demo.officer": "Demo@123",
  "demo.teller": "Demo@123",
  "demo.compliance": "Demo@123",
  "demo.it": "Demo@123",
};

let mockMode = false;
let mockData = null;
let currentUser = null;
let nextUnlockId = 5;
let initializationPromise = null;

const initialUnlockRequests = [
  {
    id: 1, referenceCode: "UNL-100001", customerName: "TIBEBU TEFERI FENTIE",
    accountNo: "1019501030289", branchCode: "101", requestedBy: "demo.officer",
    requestType: "UNLOCK", status: "PENDING_APPROVAL", reason: "Customer verified at branch.",
    createdAt: "2026-12-04T10:12:00Z",
  },
  {
    id: 2, referenceCode: "UNL-100002", customerName: "MERON TADESSE ALEMU",
    accountNo: "1000567890", branchCode: "101", requestedBy: "demo.teller",
    requestType: "RESET", status: "COMPLETED", reason: "Customer requested account reset.",
    approvedBy: "demo.manager", createdAt: "2026-12-03T08:30:00Z",
  },
  {
    id: 3, referenceCode: "UNL-100003", customerName: "TIGIST BEKELE WORKU",
    accountNo: "1000345678", branchCode: "102", requestedBy: "cbs102.manager",
    requestType: "UNLOCK", status: "REJECTED", reason: "Branch scope verification required.",
    decisionNote: "Please verify with the home branch.", createdAt: "2026-12-02T13:45:00Z",
  },
  {
    id: 4, referenceCode: "UNL-100004", customerName: "SOLOMON TESFAYE BEKELE",
    accountNo: "1000678901", branchCode: "104", requestedBy: "demo.officer",
    requestType: "UNLOCK", status: "PENDING_VERIFICATION", reason: "Dormant account review.",
    createdAt: "2026-12-01T11:00:00Z",
  },
];

const initialSmsTemplates = [
  { id: 1, code: "TXN_DEBIT", name: "Debit notification", category: "TRANSACTION", body: "A debit was made on your account." },
  { id: 2, code: "TXN_CREDIT", name: "Credit notification", category: "TRANSACTION", body: "A credit was made on your account." },
  { id: 3, code: "OTP", name: "Verification code", category: "OTP", body: "Your verification code is {{code}}." },
  { id: 4, code: "BRANCH_NOTICE", name: "Branch notice", category: "MARKETING", body: "A notice from Bunna Bank." },
];

let state = null;

function unwrap(module) {
  return module.default || module;
}

function userWithLabel(user) {
  return user ? {
    ...user,
    roleLabel: ROLE_LABELS[user.role] || user.role,
    permissions: ROLE_PERMISSIONS[user.role] || user.permissions || [],
  } : null;
}

function currentStoredUser() {
  try {
    return JSON.parse(localStorage.getItem("user") || "null");
  } catch {
    return null;
  }
}

function inCurrentScope(row) {
  if (!currentUser?.branchCode || BANK_WIDE_ROLES.has(currentUser.role)) return true;
  const branch = row.branchCode ?? row.SOL_ID ?? row.solId;
  return String(branch ?? "") === String(currentUser.branchCode);
}

function scoped(rows) {
  return rows.filter(inCurrentScope);
}

function nextId(rows) {
  return rows.reduce((maximum, row) => Math.max(maximum, Number(row.id) || 0), 0) + 1;
}

function errorResponse(config, status, message) {
  const response = {
    data: { message },
    status,
    statusText: status === 401 ? "Unauthorized" : "Not Found",
    headers: {},
    config,
  };
  throw new AxiosError(message, status === 401 ? "ERR_BAD_REQUEST" : "ERR_BAD_RESPONSE", config, null, response);
}

export function enableMockMode() {
  if (mockMode) return Promise.resolve();
  if (initializationPromise) return initializationPromise;
  initializationPromise = loadMockData().finally(() => {
    initializationPromise = null;
  });
  return initializationPromise;
}

async function loadMockData() {
  try {
    const [usersModule, accountsModule, smsModule, alertsModule, customerModule] = await Promise.all([
      import("./users.json"),
      import("./accounts.json"),
      import("./sms.json"),
      import("./alerts.json"),
      import("../data/mockData.js"),
    ]);

    mockData = {
      users: unwrap(usersModule).users,
      accounts: unwrap(accountsModule).accounts,
      smsMessages: unwrap(smsModule).smsMessages,
      alerts: unwrap(alertsModule).alerts,
      customers: customerModule.MOCK_CUSTOMERS,
      transactions: customerModule.MOCK_TRANSACTIONS,
      branches: BUNNA_BRANCHES,
    };
    state = {
      unlockRequests: initialUnlockRequests.map((item) => ({ ...item })),
      smsTemplates: initialSmsTemplates.map((item) => ({ ...item })),
      alertEvents: mockData.alerts.map((alert, index) => ({
        id: index + 1,
        eventRef: `EVT-${String(index + 1).padStart(6, "0")}`,
        channel: alert.channel || "SYSTEM",
        eventType: alert.eventType,
        status: alert.status,
        accountNo: alert.accountNo,
        errorMessage: alert.errorMessage,
        createdAt: alert.reference,
      })),
      alertRules: [
        { id: 1, code: "ATM_FAILURE", name: "ATM transaction failure", channel: "ATM", active: true, threshold: 1 },
        { id: 2, code: "POS_LIMIT", name: "POS limit exceeded", channel: "POS", active: true, threshold: 3 },
        { id: 3, code: "MOBILE_TIMEOUT", name: "Mobile timeout", channel: "MOBILE", active: true, threshold: 2 },
      ],
      auditLogs: mockData.users.slice(0, 6).map((user, index) => ({
        id: index + 1,
        actorUsername: user.username,
        branchCode: user.branchCode,
        action: "LOGIN",
        entityType: "User",
        entityId: String(user.id),
        detail: "Seeded mock session activity",
        ipAddress: "127.0.0.1",
        createdAt: "2026-12-04T10:00:00Z",
      })),
      optOuts: [{ phone: "0955678901", active: true, reason: "Customer requested opt-out" }],
    };
    nextUnlockId = nextId(state.unlockRequests);
    mockMode = true;
    console.info("Mock mode enabled; frontend requests will use local sample data.");
  } catch (error) {
    mockData = null;
    state = null;
    mockMode = false;
    console.error("Could not initialize frontend mock data.", error);
    throw error;
  }
}

export function disableMockMode() {
  mockMode = false;
  mockData = null;
  state = null;
  currentUser = null;
}

export function isMockMode() {
  return mockMode;
}

export function getMockData(endpoint) {
  return mockData?.[endpoint] || null;
}

function parseRequest(config) {
  const parsedUrl = new URL(config.url || "/", "http://mock.local");
  const path = parsedUrl.pathname.replace(/^\/api(?=\/|$)/, "").replace(/\/$/, "") || "/";
  const params = new URLSearchParams(parsedUrl.search);
  Object.entries(config.params || {}).forEach(([key, value]) => {
    if (value !== undefined && value !== null) params.set(key, String(value));
  });
  let body = config.data || {};
  if (typeof body === "string") body = body ? JSON.parse(body) : {};
  return { path, params, body };
}

function visibleCustomers() {
  const branchByAccount = new Map(mockData.accounts.map((account) => [account.accountNo, account.branchCode]));
  return scoped(mockData.customers.map((customer) => ({
    ...customer,
    branchCode: branchByAccount.get(customer.FORACID) || customer.SOL_ID,
  })));
}

function getAccountMetrics(accounts) {
  const statuses = accounts.map((account) => String(account.accountStatus || "").toUpperCase());
  return {
    total: accounts.length,
    active: statuses.filter((status) => status === "ACTIVE").length,
    frozen: statuses.filter((status) => status === "FROZEN").length,
    dormant: statuses.filter((status) => status === "DORMANT").length,
    closed: statuses.filter((status) => status === "CLOSED").length,
    lien: accounts.filter((account) => Number(account.lienAmt || 0) > 0).length,
    totalBalance: accounts.reduce((sum, account) => sum + Number(account.clrBal || 0), 0),
  };
}

function reportSummary() {
  const accounts = scoped(mockData.accounts);
  const branches = scoped(mockData.branches.map((branch) => ({
    ...branch,
    branchCode: String(branch.solId),
  })));
  const branchRows = branches.map((branch) => {
    const branchAccounts = accounts.filter((account) => String(account.branchCode) === String(branch.solId));
    return {
      code: branch.code,
      solId: branch.solId,
      district: branch.district,
      region: branch.region,
      ...getAccountMetrics(branchAccounts),
    };
  });
  const districtNames = [...new Set(branchRows.map((branch) => branch.district))];
  const districts = districtNames.map((district) => {
    const rows = branchRows.filter((branch) => branch.district === district);
    const districtAccounts = accounts.filter((account) =>
      rows.some((branch) => String(branch.solId) === String(account.branchCode))
    );
    return {
      district,
      branches: rows.length,
      ...getAccountMetrics(districtAccounts),
    };
  });
  return {
    ...getAccountMetrics(accounts),
    totalAccounts: accounts.length,
    totalCustomers: new Set(accounts.map((account) => account.custId)).size,
    totalBranches: branches.length,
    totalDistricts: districtNames.length,
    branches: branchRows,
    districts,
    dailyTransactions: [],
  };
}

function filteredAlerts() {
  return scoped(mockData.alerts);
}

function smsSummary(messages) {
  const byStatus = messages.reduce((result, message) => {
    result[message.status] = (result[message.status] || 0) + 1;
    return result;
  }, {});
  const total = messages.length;
  const delivered = byStatus.DELIVERED || 0;
  const failed = byStatus.FAILED || 0;
  const scheduled = byStatus.SCHEDULED || 0;
  const retrying = byStatus.RETRYING || 0;
  const estimatedCost = total * 0.25;
  return {
    total, delivered, failed, scheduled, retrying, estimatedCost,
    analytics: {
      total,
      deliveryRate: total ? Math.round((delivered / total) * 100) : 0,
      estimatedCost,
      daily: [{ date: "2026-12-04", total }],
      byStatus,
      byCategory: messages.reduce((result, message) => {
        result[message.category] = (result[message.category] || 0) + 1;
        return result;
      }, {}),
      failureReasons: messages.filter((message) => message.failureCode).reduce((result, message) => {
        result[message.failureCode] = (result[message.failureCode] || 0) + 1;
        return result;
      }, {}),
      providers: [{ name: "Mock SMS Gateway", sent: total, delivered }],
    },
  };
}

function unlockStats(requests) {
  return {
    total: requests.length,
    pending: requests.filter((request) => ["PENDING_APPROVAL", "PENDING_VERIFICATION"].includes(request.status)).length,
    completed: requests.filter((request) => request.status === "COMPLETED").length,
    rejected: requests.filter((request) => request.status === "REJECTED").length,
  };
}

function alertStats(alerts) {
  const open = alerts.filter((alert) => ["OPEN", "ESCALATED"].includes(alert.status)).length;
  const critical = alerts.filter((alert) => alert.severity === "CRITICAL").length;
  const customerNotified = alerts.filter((alert) => alert.customerNotified).length;
  return {
    open,
    critical,
    today: alerts.length,
    customerNotified,
    notificationRate: alerts.length ? Math.round((customerNotified / alerts.length) * 100) : 0,
  };
}

function buildResponse(config, data, status = 200) {
  return Promise.resolve({
    data,
    status,
    statusText: status === 200 ? "OK" : "Created",
    headers: {},
    config,
    request: null,
  });
}

export async function mockAdapter(config) {
  if (!mockMode || !mockData || !state) {
    errorResponse(config, 500, "Mock mode was not initialized.");
  }

  const { path, params, body } = parseRequest(config);
  const method = (config.method || "get").toUpperCase();
  const user = userWithLabel(currentStoredUser() || currentUser);
  currentUser = user;

  if (method === "POST" && path === "/auth/login") {
    const username = String(body.username || "").trim();
    const found = mockData.users.find((item) => item.username === username && item.isActive);
    if (!found || PASSWORDS[username] !== body.password) errorResponse(config, 401, "Invalid username or password.");
    currentUser = userWithLabel(found);
    return buildResponse(config, { token: `mock-token-${found.username}`, user: currentUser });
  }
  if (method === "POST" && path === "/auth-demo-login") {
    const username = DEMO_USERS_BY_ROLE[body.role];
    const found = mockData.users.find((item) => item.username === username);
    if (!found) errorResponse(config, 404, `No mock account is configured for role ${body.role}.`);
    currentUser = userWithLabel(found);
    return buildResponse(config, { token: `mock-token-${found.username}`, user: currentUser });
  }
  if (path === "/auth/me" && method === "GET") {
    if (!user) errorResponse(config, 401, "Sign in to continue.");
    return buildResponse(config, { user });
  }
  if (path === "/auth/logout" && method === "POST") {
    currentUser = null;
    return buildResponse(config, { success: true });
  }

  if (path === "/customers/search" && method === "GET") {
    const query = (params.get("q") || "").trim().toLowerCase();
    const customers = visibleCustomers().filter((customer) =>
      [customer.FORACID, customer.CUST_ID, customer.ACCT_NAME, customer.SHORT_NAME, customer.PHONE_NO]
        .some((value) => String(value || "").toLowerCase().includes(query))
    );
    return buildResponse(config, { customers });
  }
  if (path === "/customers/transactions" && method === "GET") {
    const customer = visibleCustomers().find((item) => item.FORACID === params.get("accountNo"));
    return buildResponse(config, { transactions: customer ? mockData.transactions[customer.CUST_ID] || [] : [] });
  }
  if (path === "/reports/summary" && method === "GET") return buildResponse(config, reportSummary());
  if (path === "/branches" && method === "GET") {
    const branches = scoped(mockData.branches.map((branch) => ({ ...branch, branchCode: String(branch.solId) })));
    return buildResponse(config, { branches });
  }
  if (path === "/users" && method === "GET") return buildResponse(config, scoped(mockData.users).map(userWithLabel));
  if (path === "/audit/logs" && method === "GET") return buildResponse(config, scoped(state.auditLogs));

  if (path === "/cbs-users" && method === "GET") {
    const users = scoped(mockData.users.filter((item) => item.username.startsWith("cbs")).map((item) => ({
      ...item,
      userId: item.username,
    })));
    return buildResponse(config, { users });
  }
  if (path === "/cbs-users/stats" && method === "GET") {
    const users = scoped(mockData.users.filter((item) => item.username.startsWith("cbs")));
    return buildResponse(config, {
      total: users.length,
      active: users.filter((item) => item.isActive).length,
      locked: users.filter((item) => !item.isActive).length,
    });
  }

  if (path === "/unlock/requests" && method === "GET") {
    const requests = scoped(state.unlockRequests);
    const status = params.get("status");
    return buildResponse(config, {
      requests: status ? requests.filter((request) => request.status === status) : requests,
    });
  }
  if (path === "/unlock/stats" && method === "GET") return buildResponse(config, unlockStats(scoped(state.unlockRequests)));

  if (path === "/sms/messages" && method === "GET") return buildResponse(config, mockData.smsMessages);
  if (path === "/sms/templates" && method === "GET") return buildResponse(config, state.smsTemplates);
  if (path === "/sms/opt-outs" && method === "GET") return buildResponse(config, state.optOuts);
  if (path === "/sms/stats" && method === "GET") {
    const summary = smsSummary(mockData.smsMessages);
    return buildResponse(config, summary);
  }
  if (path === "/sms/analytics" && method === "GET") {
    return buildResponse(config, smsSummary(mockData.smsMessages).analytics);
  }
  const smsDetail = path.match(/^\/sms\/messages\/(\d+)$/);
  if (smsDetail && method === "GET") {
    const message = mockData.smsMessages.find((item) => item.id === Number(smsDetail[1]));
    if (!message) errorResponse(config, 404, "Mock SMS message not found.");
    return buildResponse(config, {
      ...message,
      events: message.events || ["CREATED", "QUEUED", message.status],
    });
  }

  if (path === "/alerts" && method === "GET") return buildResponse(config, filteredAlerts());
  if (path === "/alerts/events" && method === "GET") return buildResponse(config, scoped(state.alertEvents));
  if (path === "/alerts/rules" && method === "GET") return buildResponse(config, state.alertRules);
  if (path === "/alerts/stats" && method === "GET") return buildResponse(config, alertStats(filteredAlerts()));

  errorResponse(config, 501, `Mock API does not implement ${method} ${path}.`);
}

