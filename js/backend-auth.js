(() => {
    const protocol = window.location.protocol === "https:" ? "https:" : "http:";
    const hostname = window.location.hostname || "127.0.0.1";
    const apiBase = `${protocol}//${hostname}:8080`;

    async function getCsrfToken() {
        const response = await fetch(`${apiBase}/api/auth/csrf`, {
            credentials: "include"
        });
        if (!response.ok) {
            throw new Error(`Could not prepare secure sign-in (HTTP ${response.status}).`);
        }
        const csrf = await response.json();
        const cookiePrefix = "XSRF-TOKEN=";
        const csrfCookie = document.cookie
            .split(";")
            .map((cookie) => cookie.trim())
            .find((cookie) => cookie.startsWith(cookiePrefix));
        if (!csrfCookie) {
            throw new Error("Could not read the CSRF cookie. Refresh the page and try again.");
        }
        return {
            headerName: csrf.headerName,
            token: decodeURIComponent(csrfCookie.slice(cookiePrefix.length))
        };
    }

    async function requestJson(path, options) {
        const requestOptions = options || {};
        const method = requestOptions.method || "GET";
        const headers = {};
        let body;

        if (window.location.protocol === "file:") {
            throw new Error("Open this page with VS Code Live Server, not directly from File Explorer.");
        }
        if (method !== "GET") {
            const csrf = await getCsrfToken();
            headers[csrf.headerName] = csrf.token;
        }
        if (requestOptions.body !== undefined) {
            headers["Content-Type"] = "application/json";
            body = JSON.stringify(requestOptions.body);
        }

        const response = await fetch(`${apiBase}${path}`, {
            method,
            credentials: "include",
            headers,
            body
        });
        const responseText = await response.text();
        if (!response.ok) {
            let message = `Request failed (HTTP ${response.status}).`;
            if (responseText) {
                try {
                    const errorBody = JSON.parse(responseText);
                    message = errorBody.detail || errorBody.message || errorBody.error || message;
                } catch (error) {
                    message = responseText;
                }
            }
            throw new Error(message);
        }
        return responseText ? JSON.parse(responseText) : null;
    }

    async function logout() {
        return requestJson("/api/auth/logout", { method: "POST", body: {} });
    }

    window.attendanceAuth = { requestJson, logout };
})();
