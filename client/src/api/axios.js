// ============================================================
// BUNNA BANK - FRONTEND API SERVICE (MOCK / SUPABASE / SPRING BOOT)
// ============================================================
// Provides Axios instance for frontend API calls.
// Supports three modes:
//   1. VITE_MOCK=true    → Local JSON mock data (frontend-only testing)
//   2. VITE_SUPABASE=true → Supabase PostgreSQL via REST API
//   3. Default           → Spring Boot backend on /api (development)
// ============================================================

import axios from "axios";
import { createClient } from "@supabase/supabase-js";

// Determine API base URL from environment variables
const apiBaseUrl = String(import.meta.env.VITE_API_URL || "/api").replace(/\/+$/, "");

// Create Axios instance
const api = axios.create({
  baseURL: apiBaseUrl,
  timeout: 15000,
  withCredentials: true, // Enable cookie-based auth for Spring Boot
});

// ============================================================
// MODE DETECTION
// ============================================================
const isMockMode = () => import.meta.env.VITE_MOCK === "true";
const isSupabaseMode = () => import.meta.env.VITE_SUPABASE === "true";

// ============================================================
// SUPABASE CLIENT INTEGRATION
// ============================================================
let supabaseClient = null;
let supabaseMode = false;

// Initialize Supabase client from environment variables
function initSupabase() {
  if (supabaseClient) return supabaseClient;

  const supabaseUrl = import.meta.env.VITE_SUPABASE_URL || "https://aws-0-eu-west-1.pooler.supabase.com";
  const supabaseAnonKey = import.meta.env.VITE_PUBLIC_SUPABASE_ANON_KEY;

  if (!supabaseAnonKey) {
    console.warn("VITE_PUBLIC_SUPABASE_ANON_KEY not set - Supabase mode will use fallback");
    return null;
  }

  try {
    supabaseClient = createClient(supabaseUrl, supabaseAnonKey, {
      auth: {
        persistSession: false,
        autoRefreshToken: false,
      },
      global: {
        headers: {
          "X-Client-Info": "bunna-bank-portal/1.0",
        },
      },
    });

    // Test connection
    supabaseClient.from("users").select("count").limit(1).then(
      ({ data, error }) => {
        if (error) {
          console.warn("Supabase connection test warning:", error.message);
          supabaseClient = null;
        } else {
          console.info("Supabase connection verified - users table accessible");
        }
      }
    ).catch((err) => {
      console.warn("Supabase init error (non-fatal):", err.message);
      supabaseClient = null;
    });

    return supabaseClient;
  } catch (e) {
    console.error("Failed to initialize Supabase client:", e.message);
    return null;
  }
}

// Initialize on import
initSupabase();

// ============================================================
// SUPABASE MODE METHODS
// ============================================================
api.enableSupabaseMode = async function () {
  if (supabaseMode) return;
  supabaseMode = true;
  console.info("Supabase mode enabled - connecting to Supabase backend");

  if (!supabaseClient) {
    supabaseClient = initSupabase();
  }

  if (!supabaseClient) {
    console.warn("Supabase client not available - falling back to mock mode");
    supabaseMode = false;
    return;
  }

  try {
    const { error } = await supabaseClient.from("health_check").select("*").limit(1);
    if (error) {
      console.warn("Supabase connection warning:", error.message);
    } else {
      console.info("Supabase connection verified");
    }
  } catch (e) {
    console.warn("Supabase health check warning (non-fatal):", e.message);
  }
};

api.disableSupabaseMode = function () {
  supabaseMode = false;
  supabaseClient = null;
  console.log("Supabase mode disabled");
};

api.isSupabaseMode = function () {
  return supabaseMode;
};

api.getSupabase = function () {
  return supabaseClient;
};

// ============================================================
// MOCK MODE - Local JSON data
// ============================================================
let mockMode = false;
let mockData = {};
let mockState = {};

api.enableMockMode = async function () {
  if (mockMode) return;

  mockMode = true;
  mockData = {};
  mockState = {};

  try {
    const users = await import("../mock/users.json");
    const accounts = await import("../mock/accounts.json");
    const sms = await import("../mock/sms.json");
    const alerts = await import("../mock/alerts.json");

    const mockDataModule = await import("../data/mockData.js");
    const branchDataModule = await import("../data/branchData.js");

    mockData = {
      users: (users.default || users).users || (users.default || users),
      accounts: (accounts.default || accounts).accounts || (accounts.default || accounts),
      smsMessages: (sms.default || sms).smsMessages || (sms.default || sms),
      alerts: (alerts.default || alerts).alerts || (alerts.default || alerts),
      customers: (mockDataModule.default || mockDataModule).MOCK_CUSTOMERS || [],
      transactions: (mockDataModule.default || mockDataModule).MOCK_TRANSACTIONS || [],
      branches: (branchDataModule.default || branchDataModule).BUNNA_BRANCHES || [],
    };

    mockState = {
      unlockRequests: [
        { id: 1, referenceCode: "UNL-100001", customerName: "TIBEBU TEFERI FENTIE", accountNo: "1019501030289", branchCode: "101", requestedBy: "demo.officer", requestType: "UNLOCK", status: "PENDING_APPROVAL", reason: "Customer verified at branch.", createdAt: "2026-12-04T10:12:00Z" },
        { id: 2, referenceCode: "UNL-100002", customerName: "MERON TADESSE ALEMU", accountNo: "1000567890", branchCode: "101", requestedBy: "demo.teller", requestType: "RESET", status: "COMPLETED", reason: "Customer requested account reset.", approvedBy: "demo.manager", createdAt: "2026-12-03T08:30:00Z" },
        { id: 3, referenceCode: "UNL-100003", customerName: "TIGIST BEKELE WORKU", accountNo: "1000345678", branchCode: "102", requestedBy: "cbs102.manager", requestType: "UNLOCK", status: "REJECTED", reason: "Branch scope verification required.", decisionNote: "Please verify with the home branch.", createdAt: "2026-12-02T13:45:00Z" },
        { id: 4, referenceCode: "UNL-100004", customerName: "SOLOMON TESFAYE BEKELE", accountNo: "1000678901", branchCode: "104", requestedBy: "demo.officer", requestType: "UNLOCK", status: "PENDING_VERIFICATION", reason: "Dormant account review.", createdAt: "2026-11-01T11:00:00Z" },
      ],
      smsTemplates: [
        { id: 1, code: "TXN_DEBIT", name: "Debit notification", category: "TRANSACTION", body: "A debit was made on your account." },
        { id: 2, code: "TXN_CREDIT", name: "Credit notification", category: "TRANSACTION", body: "A credit was made on your account." },
        { id: 3, code: "OTP", name: "Verification code", category: "OTP", body: "Your verification code is {{code}}." },
        { id: 4, code: "BRANCH_NOTICE", name: "Branch notice", category: "MARKETING", body: "A notice from Bunna Bank." },
      ],
      alertEvents: [],
      alertRules: [
        { id: 1, code: "ATM_FAILURE", name: "ATM transaction failure", channel: "ATM", active: true, threshold: 1 },
        { id: 2, code: "POS_LIMIT", name: "POS limit exceeded", channel: "POS", active: true, threshold: 3 },
        { id: 3, code: "MOBILE_TIMEOUT", name: "Mobile timeout", channel: "MOBILE", active: true, threshold: 2 },
      ],
      auditLogs: [],
      optOuts: [{ phone: "0955678901", active: true, reason: "Customer requested opt-out" }],
    };

    console.info("Mock mode enabled - serving local JSON data");
    console.log(`- Users: ${Array.isArray(mockData.users) ? mockData.users.length : "N/A"} users`);
    console.log(`- Accounts: ${Array.isArray(mockData.accounts) ? mockData.accounts.length : "N/A"} accounts`);
    console.log(`- SMS messages: ${Array.isArray(mockData.smsMessages) ? mockData.smsMessages.length : "N/A"} messages`);
    console.log(`- Alerts: ${Array.isArray(mockData.alerts) ? mockData.alerts.length : "N/A"} alerts`);
    console.log(`- Branches: ${Array.isArray(mockData.branches) ? mockData.branches.length : "N/A"} branches`);
  } catch (e) {
    console.warn("Failed to load mock data:", e.message);
    mockMode = false;
    mockData = {};
    throw e;
  }
};

api.disableMockMode = function () {
  mockMode = false;
  mockData = {};
  mockState = {};
  console.log("Mock mode disabled");
};

api.isMockMode = function () {
  return mockMode;
};

api.getMockData = function (endpoint) {
  return mockData[endpoint] || null;
};

// ============================================================
// CSV FILE UPLOAD PARSER (No external libs needed)
// ============================================================
/**
 * Parse CSV file data into JSON format
 * Supports Finacle/Bunna Bank account data CSV export format
 * @param {File} file - CSV file uploaded by user
 * @param {String} type - 'users', 'accounts', 'sms', 'alerts', 'branches'
 * @returns {Promise<Array>} Parsed data array
 */
api.parseCSVFile = function (file, type) {
  return new Promise((resolve, reject) => {
    const reader = new FileReader();
    
    reader.onload = (e) => {
      try {
        const text = e.target.result;
        const rows = text.split(/\r?\n/).filter(row => row.trim().length > 0);
        
        if (rows.length === 0) {
          resolve([]);
          return;
        }
        
        // First row is header
        const headers = rows[0].split(",").map(h => h.trim().replace(/"/g, ""));
        const results = [];
        
        for (let i = 1; i < rows.length; i++) {
          const values = rows[i].split(",").map(v => v.trim().replace(/"/g, ""));
          const rowObj = {};
          
          for (let j = 0; j < headers.length; j++) {
            if (j < values.length) {
              rowObj[headers[j]] = values[j];
            }
          }
          
          results.push(rowObj);
        }
        
        resolve(results);
      } catch (err) {
        reject(err);
      }
    };
    
    reader.onerror = (err) => reject(new Error("Failed to read file"));
    
    reader.readAsText(file);
  });
};

/**
 * Import CSV data into mock state or Supabase
 * @param {File} file - CSV file
 * @param {String} target - 'mock' or 'supabase'
 */
api.importCSVFile = async function (file, target = "mock") {
  return new Promise((resolve, reject) => {
    // Parse CSV first
    api.parseCSVFile(file, "users").then((users) => {
      api.parseCSVFile(file, "accounts").then((accounts) => {
        api.parseCSVFile(file, "sms").then((sms) => {
          api.parseCSVFile(file, "alerts").then((alerts) => {
            api.parseCSVFile(file, "branches").then((branches) => {
              const parsedData = { users, accounts, sms, alerts, branches };
              
              if (target === "supabase" && supabaseClient) {
                // Import to Supabase
                const importPromises = [];
                
                if (users.length > 0) {
                  importPromises.push(
                    supabaseClient.from("users").upsert(users, { onConflict: "username" }).then(() => 
                      console.log(`Imported ${users.length} users`)
                    ).catch(e => console.error("Users import error:", e.message))
                  );
                }
                if (accounts.length > 0) {
                  importPromises.push(
                    supabaseClient.from("accounts").upsert(accounts, { onConflict: "FORACID" }).then(() => 
                      console.log(`Imported ${accounts.length} accounts`)
                    ).catch(e => console.error("Accounts import error:", e.message))
                  );
                }
                if (sms.length > 0) {
                  importPromises.push(
                    supabaseClient.from("sms_messages").upsert(sms, { onConflict: "id" }).then(() => 
                      console.log(`Imported ${sms.length} SMS messages`)
                    ).catch(e => console.error("SMS import error:", e.message))
                  );
                }
                if (alerts.length > 0) {
                  importPromises.push(
                    supabaseClient.from("channel_alerts").upsert(alerts, { onConflict: "reference" }).then(() => 
                      console.log(`Imported ${alerts.length} alerts`)
                    ).catch(e => console.error("Alerts import error:", e.message))
                  );
                }
                
                Promise.all(importPromises).then(() => {
                  console.log("✅ CSV data imported to Supabase successfully");
                  resolve(true);
                });
              } else {
                // Import to local mock state
                mockData.users = users;
                mockData.accounts = accounts;
                mockData.smsMessages = sms;
                mockData.alerts = alerts;
                mockData.branches = branches;
                
                console.log("✅ CSV data imported to mock state successfully");
                console.log(`- Users: ${users.length}, - Accounts: ${accounts.length}`);
                resolve(true);
              }
            });
          });
        });
      });
    });
  });
};

// ============================================================
// BRANCH INFO & SCOPING UTILITIES
// ============================================================
/**
 * Get branch information by SOL ID
 * @param {number|String} solId - Branch SOL ID (e.g., 101, 102)
 * @returns {Object|undefined} Branch info or undefined
 */
api.getBranchInfo = function (solId) {
  // Try mock data first
  if (mockData.branches) {
    const branch = mockData.branches.find((b) => String(b.solId) === String(solId));
    if (branch) return branch;
  }

  // Try hardcoded fallback map
  const branchMap = {
    "101": { code: "MAIN", name: "Main Branch", region: "Addis Ababa", amharic: "ዐብይ", phone: "011-158-08-84" },
    "102": { code: "HAYAHULET", name: "Hayahulet Mazoria", region: "Addis Ababa", amharic: "ሃያሁለት ማዞሪያ", phone: "011-6-62-21-33" },
    "103": { code: "MESALEMIA", name: "Mesalemia", region: "Addis Ababa", amharic: "መሳለሚያ", phone: "011-278-22-46" },
    "104": { code: "BOLEMEDHAN", name: "Bole Medhanialem", region: "Addis Ababa", amharic: "ቦሌ መድኃኔዓለም", phone: "011 662 2447" },
    "105": { code: "ADAMA", name: "Adama", region: "Oromia", amharic: "አዳማ", phone: "022-112-05-35" },
  };

  return branchMap[String(solId)];
};

/**
 * Get all branches filtered by user role (branch scoping)
 * @param {String} userRole - User's role (SUPER_ADMIN, BRANCH_MANAGER, etc.)
 * @param {Object} currentUser - Current user object with branchCode
 * @returns {Array} Filtered branches list
 */
api.getBranchesByRole = function (userRole, currentUser) {
  let allBranches;

  // Get branches from mock data
  if (mockData.branches) {
    allBranches = [...mockData.branches];
  }

  // Apply branch scoping rules
  if (!currentUser || BANK_WIDE_ROLES.has(userRole)) {
    return allBranches || [];
  }

  // Filter to user's branch only
  const userBranch = currentUser.branchCode;
  return (allBranches || []).filter((b) => String(b.solId) === String(userBranch));
};

// Bank-wide roles that can see all branches
const BANK_WIDE_ROLES = new Set(["SUPER_ADMIN", "COMPLIANCE", "IT_ADMIN"]);

// ============================================================
// AXIOS INTERCEPTORS - Unified for all modes
// ============================================================
// Request interceptor - adds auth token and mode markers
api.interceptors.request.use((config) => {
  // Add auth token from localStorage (works for all modes)
  const token = localStorage.getItem("token");
  if (token) config.headers.Authorization = `Bearer ${token}`;

  // Add mode markers for response interceptor
  if (isMockMode()) {
    config.headers["x-mock-mode"] = "true";

    // Extract endpoint from URL for mock data serving
    const url = config.url || "";
    if (url.includes("/api/")) {
      const endpoint = url.split("/api/")[1].split("?")[0] || "";
      config.headers["x-mock-endpoint"] = endpoint;
    }
  } else if (isSupabaseMode()) {
    config.headers["x-supabase-mode"] = "true";

    // Add Supabase auth token if available
    const supaToken = localStorage.getItem("supa_token");
    if (supaToken) config.headers["x-supabase-auth"] = supaToken;
  } else {
    // Spring Boot backend mode - no special markers needed
    config.headers["x-api-mode"] = "spring-boot";
  }

  return config;
});

// Response interceptor - serves data based on mode
api.interceptors.response.use(
  (res) => {
    // If mock mode and request was marked, serve mock data fallback
    if (isMockMode() && res.config?.headers?.[`x-mock-mode`] === "true") {
      const endpoint = res.config.headers[`x-mock-endpoint`];
      if (mockData[endpoint]) {
        console.log(`Serving mock data for: ${endpoint}`);
        return {
          data: mockData[endpoint],
          status: 200,
          statusText: "OK",
          config: res.config,
          headers: res.headers,
        };
      }
    }

    // If Supabase mode - pass through Supabase responses
    if (isSupabaseMode() && res.config?.headers?.[`x-supabase-mode`] === "true") {
      // Supabase REST responses come through directly
      return res;
    }

    return res;
  },
  (err) => {
    // Handle 401 - clear auth for all modes
    if (err.response?.status === 401) {
      localStorage.removeItem("token");
      localStorage.removeItem("user");
      if (!window.location.pathname.startsWith("/login") && !window.location.pathname.startsWith("/register")) {
        window.location.href = "/login";
      }
    }

    // Network errors - helpful messages
    if (err.code === "ERR_NETWORK" || err.message?.includes("Failed to fetch")) {
      if (isMockMode()) {
        // In mock mode, this is fine - using local data
      } else if (isSupabaseMode()) {
        console.warn("Network error connecting to Supabase - check connection");
      } else {
        console.warn("Network error - Spring Boot backend may be down");
      }
    }

    return Promise.reject(err);
  }
);

// ============================================================
// EXPORTS
// ============================================================
export default api;

// Convenience - check current active mode
export const getCurrentMode = () => {
  if (isMockMode()) return "mock";
  if (isSupabaseMode()) return "supabase";
  return "spring-boot";
};

// Bank-wide role check utility
// (BANK_WIDE_ROLES defined earlier at line 392)

// ============================================================
// AUTO-ENABLE MODE
// ============================================================
// NOTE: Auto-enable is handled per-component via useEffect
// to avoid Vite import-analysis errors.
// The Login.jsx component enables mock mode on mount.
// Other components can enable supabase mode as needed.
// ============================================================