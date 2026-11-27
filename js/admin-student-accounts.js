const accountPanel = document.getElementById("account-panel");
const bulkImportForm = document.getElementById("bulk-import-form");
const studentAccountForm = document.getElementById("student-account-form");
const sessionMessage = document.getElementById("session-message");
const importMessage = document.getElementById("import-message");
const accountMessage = document.getElementById("account-message");
const credentialsPanel = document.getElementById("credentials-panel");
const credentialsList = document.getElementById("credentials-list");
const logoutButton = document.getElementById("logout-button");
const managementMessage = document.getElementById("management-message");
const studentsList = document.getElementById("managed-students-list");
const adminsList = document.getElementById("managed-admins-list");
const subjectsList = document.getElementById("managed-subjects-list");
const archivedSubjectsList = document.getElementById("archived-subjects-list");
const subjectArchiveSelect = document.getElementById("subject-to-archive");
const archiveSubjectButton = document.getElementById("archive-subject-button");
const studentSearch = document.getElementById("student-account-search");
const enrollmentEditor = document.getElementById("enrollment-editor");
const enrollmentStudentName = document.getElementById("enrollment-student-name");
const enrollmentOptions = document.getElementById("subject-enrollment-options");
const enrollmentMessage = document.getElementById("enrollment-message");
const temporaryPasswordPanel = document.getElementById("temporary-password-panel");
const temporaryPasswordLabel = document.getElementById("temporary-password-label");
const temporaryPasswordValue = document.getElementById("temporary-password-value");
let managedStudents = [];
let managedAdmins = [];
let subjectOfferings = [];
let archivedSubjectOfferings = [];
let selectedEnrollmentStudentId = null;
let temporaryCredentials = [];

function showMessage(element, text, kind) {
    element.textContent = text;
    element.className = `message${kind ? ` ${kind}` : ""}`;
}

function addTableCell(row, value) {
    const cell = document.createElement("td");
    cell.textContent = value;
    row.appendChild(cell);
    return cell;
}

function createActionButton(text, action, identifier, secondary) {
    const button = document.createElement("button");
    button.type = "button";
    button.textContent = text;
    button.dataset.action = action;
    button.dataset.identifier = String(identifier);
    if (secondary) {
        button.className = "secondary-button";
    }
    return button;
}

function addEmptyTableRow(tbody, columnCount, message) {
    const row = document.createElement("tr");
    const cell = addTableCell(row, message);
    cell.colSpan = columnCount;
    tbody.appendChild(row);
}

function renderStudentAccounts() {
    const query = studentSearch.value.trim().toLowerCase();
    const matchingStudents = managedStudents.filter((student) => [
        student.studentId,
        student.fullName,
        student.username
    ].some((value) => String(value || "").toLowerCase().includes(query)));
    studentsList.replaceChildren();

    if (matchingStudents.length === 0) {
        addEmptyTableRow(studentsList, 6, "No matching student accounts.");
        return;
    }

    matchingStudents.forEach((student) => {
        const row = document.createElement("tr");
        addTableCell(row, student.studentId);
        addTableCell(row, student.fullName);
        addTableCell(row, student.username);
        addTableCell(row, `Grade ${student.grade} · ${student.track} · ${student.section}`);
        addTableCell(row, student.accountStatus);
        const actions = document.createElement("td");
        actions.className = "action-cell";
        actions.append(
            createActionButton("Subjects", "subjects", student.studentId, true),
            createActionButton("Reset password", "reset-password", student.studentId, true),
            createActionButton(
                student.accountStatus === "active" ? "Deactivate" : "Reactivate",
                "status",
                student.studentId,
                true
            )
        );
        row.appendChild(actions);
        studentsList.appendChild(row);
    });
}

function renderAdminAccounts() {
    adminsList.replaceChildren();
    if (managedAdmins.length === 0) {
        addEmptyTableRow(adminsList, 5, "No ordinary admin accounts.");
        return;
    }

    managedAdmins.forEach((admin) => {
        const row = document.createElement("tr");
        addTableCell(row, admin.fullName);
        addTableCell(row, admin.username);
        addTableCell(row, admin.position.replace(/_/g, " "));
        addTableCell(row, admin.accountStatus);
        const actions = document.createElement("td");
        actions.className = "action-cell";
        actions.append(
            createActionButton("Reset password", "reset-password", admin.adminId, true),
            createActionButton(
                admin.accountStatus === "active" ? "Deactivate" : "Reactivate",
                "status",
                admin.adminId,
                true
            )
        );
        row.appendChild(actions);
        adminsList.appendChild(row);
    });
}

function subjectOfferingLabel(subject) {
    const classDetails = [
        subject.grade ? `Grade ${subject.grade}` : null,
        subject.track || null,
        subject.section ? `Section ${subject.section}` : null
    ].filter(Boolean).join(", ") || "Any class";
    return `${subject.subjectName} — ${classDetails}`;
}

function renderSubjectOfferings() {
    subjectsList.replaceChildren();
    const selectedSubjectId = subjectArchiveSelect.value;
    subjectArchiveSelect.replaceChildren();

    const placeholder = document.createElement("option");
    placeholder.value = "";
    placeholder.textContent = subjectOfferings.length ? "Select subject" : "No active subjects available";
    subjectArchiveSelect.appendChild(placeholder);

    subjectOfferings.forEach((subject) => {
        const option = document.createElement("option");
        option.value = String(subject.subjectId);
        option.textContent = subjectOfferingLabel(subject);
        subjectArchiveSelect.appendChild(option);
    });

    if (subjectOfferings.some((subject) => String(subject.subjectId) === selectedSubjectId)) {
        subjectArchiveSelect.value = selectedSubjectId;
    }
    updateArchiveSubjectButton();

    if (subjectOfferings.length === 0) {
        addEmptyTableRow(subjectsList, 4, "No active offerings. Add one above or restore an archived subject.");
        return;
    }

    subjectOfferings.forEach((subject) => {
        const row = document.createElement("tr");
        addTableCell(row, subject.subjectName);
        addTableCell(row, subject.grade ? `Grade ${subject.grade}` : "Any");
        addTableCell(row, subject.track || "Any");
        addTableCell(row, subject.section ? `Section ${subject.section}` : "Any");
        subjectsList.appendChild(row);
    });
}

function renderArchivedSubjectOfferings() {
    archivedSubjectsList.replaceChildren();
    if (archivedSubjectOfferings.length === 0) {
        addEmptyTableRow(archivedSubjectsList, 5, "No archived subject offerings.");
        return;
    }

    archivedSubjectOfferings.forEach((subject) => {
        const row = document.createElement("tr");
        addTableCell(row, subject.subjectName);
        addTableCell(row, subject.grade ? `Grade ${subject.grade}` : "Any");
        addTableCell(row, subject.track || "Any");
        addTableCell(row, subject.section ? `Section ${subject.section}` : "Any");
        const actions = document.createElement("td");
        actions.className = "action-cell";
        actions.append(createActionButton("Restore", "restore-subject", subject.subjectId, true));
        row.appendChild(actions);
        archivedSubjectsList.appendChild(row);
    });
}

function updateArchiveSubjectButton() {
    archiveSubjectButton.disabled = !subjectArchiveSelect.value;
}

async function refreshManagementData() {
    showMessage(managementMessage, "Loading account and subject lists...", "");
    try {
        [managedStudents, managedAdmins, subjectOfferings, archivedSubjectOfferings] = await Promise.all([
            window.attendanceAuth.requestJson("/api/admin/management/students"),
            window.attendanceAuth.requestJson("/api/admin/management/admins"),
            window.attendanceAuth.requestJson("/api/admin/management/subjects"),
            window.attendanceAuth.requestJson("/api/admin/management/subjects/archived")
        ]);
        renderStudentAccounts();
        renderAdminAccounts();
        renderSubjectOfferings();
        renderArchivedSubjectOfferings();
        showMessage(managementMessage, "Account and subject lists are up to date.", "success");
    } catch (error) {
        showMessage(managementMessage, error.message, "error");
    }
}

function showTemporaryPassword(credential) {
    const accountType = credential.accountType === "student" ? "Student" : "Admin";
    temporaryPasswordLabel.textContent =
        `${accountType} account ${credential.identifier} (${credential.username})`;
    temporaryPasswordValue.value = credential.temporaryPassword;
    temporaryPasswordPanel.hidden = false;
    temporaryPasswordPanel.scrollIntoView({ behavior: "smooth", block: "center" });
}

function clearTemporaryPassword() {
    temporaryPasswordValue.value = "";
    temporaryPasswordLabel.textContent = "";
    temporaryPasswordPanel.hidden = true;
}

async function openEnrollmentEditor(studentId) {
    const student = managedStudents.find((item) => item.studentId === studentId);
    if (!student) {
        showMessage(managementMessage, "The selected student account is no longer in the list.", "error");
        return;
    }

    selectedEnrollmentStudentId = studentId;
    enrollmentStudentName.textContent = `${student.fullName} (${student.studentId})`;
    enrollmentEditor.hidden = false;
    showMessage(enrollmentMessage, "Loading subject enrollments...", "");
    enrollmentOptions.replaceChildren();

    const legend = document.createElement("legend");
    legend.textContent = "Subjects assigned to this student";
    enrollmentOptions.appendChild(legend);

    try {
        const enrolledSubjects = await window.attendanceAuth.requestJson(
            `/api/admin/management/students/${encodeURIComponent(studentId)}/subjects`
        );
        const enrolledIds = new Set(enrolledSubjects.map((subject) => subject.subjectId));
        if (subjectOfferings.length === 0) {
            showMessage(enrollmentMessage, "Create a subject offering before enrolling students.", "error");
            return;
        }

        subjectOfferings.forEach((subject) => {
            const label = document.createElement("label");
            label.className = "subject-option";
            const checkbox = document.createElement("input");
            checkbox.type = "checkbox";
            checkbox.value = String(subject.subjectId);
            checkbox.checked = enrolledIds.has(subject.subjectId);
            const classDetails = [
                subject.grade ? `Grade ${subject.grade}` : null,
                subject.track || null,
                subject.section ? `Section ${subject.section}` : null
            ].filter(Boolean);
            label.append(checkbox, document.createTextNode(
                classDetails.length
                    ? `${subject.subjectName} — ${classDetails.join(", ")}`
                    : `${subject.subjectName} — Any class`
            ));
            enrollmentOptions.appendChild(label);
        });
        showMessage(enrollmentMessage, "Changes take effect today and preserve earlier enrollment history.", "");
        enrollmentEditor.scrollIntoView({ behavior: "smooth", block: "center" });
    } catch (error) {
        showMessage(enrollmentMessage, error.message, "error");
    }
}

function parseCsv(text) {
    const rows = [];
    let row = [];
    let field = "";
    let quoted = false;

    for (let index = 0; index < text.length; index += 1) {
        const character = text[index];
        if (quoted) {
            if (character === '"' && text[index + 1] === '"') {
                field += '"';
                index += 1;
            } else if (character === '"') {
                quoted = false;
            } else {
                field += character;
            }
        } else if (character === '"' && field.length === 0) {
            quoted = true;
        } else if (character === ",") {
            row.push(field);
            field = "";
        } else if (character === "\n" || character === "\r") {
            row.push(field);
            if (row.some((value) => value.trim() !== "")) {
                rows.push(row);
            }
            row = [];
            field = "";
            if (character === "\r" && text[index + 1] === "\n") {
                index += 1;
            }
        } else {
            field += character;
        }
    }

    if (quoted) {
        throw new Error("The CSV has an unfinished quoted field.");
    }
    if (field.length > 0 || row.length > 0) {
        row.push(field);
        if (row.some((value) => value.trim() !== "")) {
            rows.push(row);
        }
    }
    return rows;
}

function normalizeHeader(value) {
    return value.replace(/^\uFEFF/, "").trim().toLowerCase().replace(/[\s_-]/g, "");
}

function findHeaderIndex(headers, names) {
    return headers.findIndex((header) => names.includes(header));
}

function parseRosterCsv(text) {
    const rows = parseCsv(text);
    if (rows.length < 2) {
        throw new Error("The CSV must include a header row and at least one student.");
    }

    const headers = rows[0].map(normalizeHeader);
    if (headers.includes("password") || headers.includes("initialpassword")) {
        throw new Error("Use the sanitized import CSV without a password column.");
    }

    const columns = {
        studentId: findHeaderIndex(headers, ["studentid", "studentno", "studentnumber"]),
        username: findHeaderIndex(headers, ["username"]),
        fullName: findHeaderIndex(headers, ["fullname", "name"]),
        grade: findHeaderIndex(headers, ["grade", "gradelevel"]),
        track: findHeaderIndex(headers, ["track", "strand"]),
        section: findHeaderIndex(headers, ["section"])
    };
    const missingHeaders = Object.keys(columns).filter((key) => columns[key] < 0);
    if (missingHeaders.length > 0) {
        throw new Error("The CSV needs Student ID, username, full name, grade, track/strand, and section columns.");
    }

    const students = [];
    const studentIds = new Set();
    const usernames = new Set();
    rows.slice(1).forEach((values, index) => {
        const student = {};
        Object.keys(columns).forEach((key) => {
            student[key] = (values[columns[key]] || "").trim();
        });
        if (Object.values(student).every((value) => value === "")) {
            return;
        }
        if (Object.values(student).some((value) => value === "")) {
            throw new Error(`CSV row ${index + 2} is missing a required student field.`);
        }

        const normalizedId = student.studentId.toLowerCase();
        const normalizedUsername = student.username.toLowerCase();
        if (studentIds.has(normalizedId)) {
            throw new Error(`CSV has a duplicate Student ID on row ${index + 2}.`);
        }
        if (usernames.has(normalizedUsername)) {
            throw new Error(`CSV has a duplicate username on row ${index + 2}.`);
        }
        studentIds.add(normalizedId);
        usernames.add(normalizedUsername);
        students.push(student);
    });

    if (students.length === 0 || students.length > 250) {
        throw new Error("Import between 1 and 250 student accounts at a time.");
    }
    return students;
}

function addCredentialRow(credential) {
    const row = document.createElement("tr");
    [
        credential.studentId,
        credential.username,
        credential.fullName,
        credential.initialPassword
    ].forEach((value) => {
        const cell = document.createElement("td");
        cell.textContent = value;
        row.appendChild(cell);
    });
    credentialsList.appendChild(row);
}

function escapeCsv(value) {
    return `"${String(value).replace(/"/g, '""')}"`;
}

function downloadCredentials() {
    const headers = ["Student ID", "Username", "Full Name", "Temporary Password"];
    const rows = temporaryCredentials.map((credential) => [
        credential.studentId,
        credential.username,
        credential.fullName,
        credential.initialPassword
    ]);
    const csv = [headers, ...rows].map((row) => row.map(escapeCsv).join(",")).join("\r\n");
    const url = URL.createObjectURL(new Blob([csv], { type: "text/csv;charset=utf-8" }));
    const link = document.createElement("a");
    link.href = url;
    link.download = "student-temporary-credentials.csv";
    link.click();
    window.setTimeout(() => URL.revokeObjectURL(url), 0);
}

async function loadAdminSession() {
    try {
        const account = await window.attendanceAuth.requestJson("/api/auth/me");
        if (account.mustChangePassword) {
            window.location.replace("admin-account.html");
            return;
        }
        if (account.authority !== "ROLE_MASTER_ADMIN") {
            showMessage(sessionMessage, "Only the master admin can manage student accounts.", "error");
            return;
        }
        accountPanel.hidden = false;
        showMessage(sessionMessage, `Signed in as ${account.username}.`, "success");
        await refreshManagementData();
    } catch (error) {
        showMessage(
            sessionMessage,
            `${error.message} Sign in at index.html, then return to this page.`,
            "error"
        );
    }
}

bulkImportForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    credentialsPanel.hidden = true;
    credentialsList.replaceChildren();
    temporaryCredentials = [];
    const submitButton = bulkImportForm.querySelector('button[type="submit"]');
    const file = bulkImportForm.elements.roster.files[0];
    submitButton.disabled = true;
    showMessage(importMessage, "Validating roster...", "");

    try {
        if (!file) {
            throw new Error("Choose the sanitized roster CSV file first.");
        }
        const students = parseRosterCsv(await file.text());
        showMessage(importMessage, `Creating ${students.length} student accounts...`, "");
        temporaryCredentials = await window.attendanceAuth.requestJson("/api/admin/students/bulk", {
            method: "POST",
            body: { students }
        });
        temporaryCredentials.forEach(addCredentialRow);
        credentialsPanel.hidden = false;
        bulkImportForm.reset();
        await refreshManagementData();
        showMessage(
            importMessage,
            `Created ${temporaryCredentials.length} accounts. Save and distribute each temporary password privately.`,
            "success"
        );
    } catch (error) {
        temporaryCredentials = [];
        credentialsPanel.hidden = true;
        showMessage(importMessage, error.message, "error");
    } finally {
        submitButton.disabled = false;
    }
});

studentAccountForm.addEventListener("submit", async (event) => {
    event.preventDefault();
    showMessage(accountMessage, "Creating account...", "");
    const submitButton = studentAccountForm.querySelector('button[type="submit"]');
    const passwordInput = studentAccountForm.elements.initialPassword;
    const formData = new FormData(studentAccountForm);
    submitButton.disabled = true;
    try {
        const account = await window.attendanceAuth.requestJson("/api/admin/students", {
            method: "POST",
            body: {
                studentId: formData.get("studentId"),
                username: formData.get("username"),
                fullName: formData.get("fullName"),
                grade: formData.get("grade"),
                track: formData.get("track"),
                section: formData.get("section"),
                initialPassword: formData.get("initialPassword")
            }
        });
        studentAccountForm.reset();
        await refreshManagementData();
        showMessage(
            accountMessage,
            `Created account for ${account.fullName} (username: ${account.username}).`,
            "success"
        );
    } catch (error) {
        showMessage(accountMessage, error.message, "error");
    } finally {
        passwordInput.value = "";
        submitButton.disabled = false;
    }
});

document.getElementById("download-credentials").addEventListener("click", downloadCredentials);
document.getElementById("refresh-management-data").addEventListener("click", refreshManagementData);
studentSearch.addEventListener("input", renderStudentAccounts);

studentsList.addEventListener("click", async (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button) {
        return;
    }

    const studentId = button.dataset.identifier;
    if (button.dataset.action === "subjects") {
        await openEnrollmentEditor(studentId);
        return;
    }
    if (button.dataset.action === "reset-password") {
        if (!window.confirm(`Reset the password for student ${studentId}?`)) {
            return;
        }
        clearTemporaryPassword();
        button.disabled = true;
        try {
            const credential = await window.attendanceAuth.requestJson(
                `/api/admin/management/students/${encodeURIComponent(studentId)}/reset-password`,
                { method: "POST" }
            );
            showTemporaryPassword(credential);
            showMessage(managementMessage, "Password reset. Save and share the temporary password privately.", "success");
        } catch (error) {
            showMessage(managementMessage, error.message, "error");
        } finally {
            button.disabled = false;
        }
        return;
    }
    if (button.dataset.action === "status") {
        const student = managedStudents.find((item) => item.studentId === studentId);
        const nextStatus = student.accountStatus === "active" ? "disabled" : "active";
        if (nextStatus === "disabled"
                && !window.confirm(`Deactivate ${student.fullName}? Their attendance history will be kept.`)) {
            return;
        }
        button.disabled = true;
        try {
            await window.attendanceAuth.requestJson(
                `/api/admin/management/students/${encodeURIComponent(studentId)}/status`,
                { method: "PUT", body: { accountStatus: nextStatus } }
            );
            showMessage(
                managementMessage,
                nextStatus === "active" ? "Student account reactivated." : "Student account deactivated; history kept.",
                "success"
            );
            await refreshManagementData();
        } catch (error) {
            showMessage(managementMessage, error.message, "error");
        } finally {
            button.disabled = false;
        }
    }
});

adminsList.addEventListener("click", async (event) => {
    const button = event.target.closest("button[data-action]");
    if (!button) {
        return;
    }

    const adminId = button.dataset.identifier;
    const admin = managedAdmins.find((item) => String(item.adminId) === adminId);
    if (!admin) {
        showMessage(managementMessage, "The selected admin account is no longer in the list.", "error");
        return;
    }

    if (button.dataset.action === "reset-password") {
        if (!window.confirm(`Reset the password for ${admin.fullName}?`)) {
            return;
        }
        clearTemporaryPassword();
        button.disabled = true;
        try {
            const credential = await window.attendanceAuth.requestJson(
                `/api/admin/management/admins/${encodeURIComponent(adminId)}/reset-password`,
                { method: "POST" }
            );
            showTemporaryPassword(credential);
            showMessage(managementMessage, "Password reset. Share the temporary password privately.", "success");
        } catch (error) {
            showMessage(managementMessage, error.message, "error");
        } finally {
            button.disabled = false;
        }
        return;
    }

    if (button.dataset.action === "status") {
        const nextStatus = admin.accountStatus === "active" ? "disabled" : "active";
        if (nextStatus === "disabled"
                && !window.confirm(`Deactivate ${admin.fullName}? Their account and existing records will be kept.`)) {
            return;
        }
        button.disabled = true;
        try {
            await window.attendanceAuth.requestJson(
                `/api/admin/management/admins/${encodeURIComponent(adminId)}/status`,
                { method: "PUT", body: { accountStatus: nextStatus } }
            );
            showMessage(
                managementMessage,
                nextStatus === "active" ? "Admin account reactivated." : "Admin account deactivated; records kept.",
                "success"
            );
            await refreshManagementData();
        } catch (error) {
            showMessage(managementMessage, error.message, "error");
        } finally {
            button.disabled = false;
        }
    }
});

document.getElementById("enrollment-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    if (!selectedEnrollmentStudentId) {
        showMessage(enrollmentMessage, "Select a student first.", "error");
        return;
    }

    const submitButton = event.currentTarget.querySelector('button[type="submit"]');
    const subjectIds = Array.from(enrollmentOptions.querySelectorAll('input[type="checkbox"]:checked'))
        .map((checkbox) => Number(checkbox.value));
    submitButton.disabled = true;
    showMessage(enrollmentMessage, "Saving subject enrollments...", "");
    try {
        await window.attendanceAuth.requestJson(
            `/api/admin/management/students/${encodeURIComponent(selectedEnrollmentStudentId)}/subjects`,
            { method: "PUT", body: { subjectIds } }
        );
        showMessage(enrollmentMessage, "Subject enrollments saved. Previous enrollment history is preserved.", "success");
    } catch (error) {
        showMessage(enrollmentMessage, error.message, "error");
    } finally {
        submitButton.disabled = false;
    }
});

document.getElementById("close-enrollment-editor").addEventListener("click", () => {
    selectedEnrollmentStudentId = null;
    enrollmentEditor.hidden = true;
    enrollmentOptions.replaceChildren();
    showMessage(enrollmentMessage, "", "");
});

document.getElementById("admin-account-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const submitButton = form.querySelector('button[type="submit"]');
    const formData = new FormData(form);
    submitButton.disabled = true;
    clearTemporaryPassword();
    showMessage(document.getElementById("admin-account-message"), "Creating admin account...", "");
    try {
        const credential = await window.attendanceAuth.requestJson("/api/admin/management/admins", {
            method: "POST",
            body: {
                fullName: formData.get("fullName"),
                username: formData.get("username"),
                position: formData.get("position")
            }
        });
        form.reset();
        showTemporaryPassword(credential);
        showMessage(document.getElementById("admin-account-message"), "Admin account created.", "success");
        await refreshManagementData();
    } catch (error) {
        showMessage(document.getElementById("admin-account-message"), error.message, "error");
    } finally {
        submitButton.disabled = false;
    }
});

document.getElementById("subject-form").addEventListener("submit", async (event) => {
    event.preventDefault();
    const form = event.currentTarget;
    const submitButton = form.querySelector('button[type="submit"]');
    const formData = new FormData(form);
    submitButton.disabled = true;
    showMessage(document.getElementById("subject-message"), "Adding subject offering...", "");
    try {
        await window.attendanceAuth.requestJson("/api/admin/management/subjects", {
            method: "POST",
            body: {
                subjectName: formData.get("subjectName"),
                grade: formData.get("grade"),
                track: formData.get("track"),
                section: formData.get("section")
            }
        });

        form.reset();
        showMessage(document.getElementById("subject-message"), "Subject offering added.", "success");
        await refreshManagementData();
    } catch (error) {
        showMessage(document.getElementById("subject-message"), error.message, "error");
    } finally {
        submitButton.disabled = false;
    }
});

subjectArchiveSelect.addEventListener("change", updateArchiveSubjectButton);
archiveSubjectButton.addEventListener("click", async () => {
    const subject = subjectOfferings.find(
        (item) => String(item.subjectId) === subjectArchiveSelect.value
    );
    if (!subject) {
        showMessage(document.getElementById("subject-message"), "Select a subject to archive.", "error");
        return;
    }
    if (!window.confirm(
        `Archive "${subjectOfferingLabel(subject)}"? It will be removed from active lists, but enrollment and attendance history will be kept.`
    )) {
        return;
    }

    archiveSubjectButton.disabled = true;
    showMessage(document.getElementById("subject-message"), "Archiving subject...", "");
    try {
        await window.attendanceAuth.requestJson(
            `/api/admin/management/subjects/${encodeURIComponent(subject.subjectId)}`,
            { method: "DELETE" }
        );
        showMessage(
            document.getElementById("subject-message"),
            "Subject archived. Enrollment and attendance history were kept.",
            "success"
        );
        await refreshManagementData();
    } catch (error) {
        showMessage(document.getElementById("subject-message"), error.message, "error");
    } finally {
        updateArchiveSubjectButton();
    }
});

archivedSubjectsList.addEventListener("click", async (event) => {
    const button = event.target.closest('button[data-action="restore-subject"]');
    if (!button) {
        return;
    }

    const subject = archivedSubjectOfferings.find(
        (item) => String(item.subjectId) === button.dataset.identifier
    );
    if (!subject) {
        showMessage(document.getElementById("subject-message"), "The archived subject is no longer available.", "error");
        return;
    }
    if (!window.confirm(
        `Restore "${subjectOfferingLabel(subject)}" to active subject offerings? Its enrollment and attendance history will be kept.`
    )) {
        return;
    }

    button.disabled = true;
    showMessage(document.getElementById("subject-message"), "Restoring subject...", "");
    try {
        await window.attendanceAuth.requestJson(
            `/api/admin/management/subjects/${encodeURIComponent(subject.subjectId)}/restore`,
            { method: "PUT" }
        );
        showMessage(document.getElementById("subject-message"), "Subject restored.", "success");
        await refreshManagementData();
    } catch (error) {
        showMessage(document.getElementById("subject-message"), error.message, "error");
    } finally {
        button.disabled = false;
    }
});

document.getElementById("dismiss-temporary-password").addEventListener("click", clearTemporaryPassword);
logoutButton.addEventListener("click", async () => {
    logoutButton.disabled = true;
    try {
        await window.attendanceAuth.logout();
        window.location.replace("index.html");
    } catch (error) {
        showMessage(accountMessage, `Could not sign out: ${error.message}`, "error");
        logoutButton.disabled = false;
    }
});

loadAdminSession();
