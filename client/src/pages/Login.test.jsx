// Runtime validation coverage for: login page rendering
import { describe, expect, it } from "vitest";
import { renderToStaticMarkup } from "react-dom/server";
import { StaticRouter } from "react-router-dom/server";
import LoginPage, { DemoLoginButtons } from "./Login.jsx";

describe("login page", () => {
  it("renders the traditional sign-in form", () => {
    const markup = renderToStaticMarkup(
      <StaticRouter location="/login">
        <LoginPage />
      </StaticRouter>
    );

    expect(markup).toContain("Username");
    expect(markup).toContain("Password");
    expect(markup).toContain("Sign In");
  });

  it("renders the demo-role selector without a runtime error", () => {
    const markup = renderToStaticMarkup(
      <DemoLoginButtons
        demoLogin={() => {}}
        DEMO_ROLES={[{ role: "SUPER_ADMIN", label: "Super Admin", desc: "Everything", color: "from-amber-500 to-amber-700" }]}
        demoLoading=""
        errors={{}}
        toggleLoginMode={() => {}}
      />
    );

    expect(markup).toContain("Super Admin");
    expect(markup).toContain("Use username and password instead");
  });
});
