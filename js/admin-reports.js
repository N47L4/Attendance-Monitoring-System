const reportSubject = document.querySelector("#report-subject");
const reportFromDate = document.querySelector("#report-from-date");
const reportToDate = document.querySelector("#report-to-date");
const generateReportButton = document.querySelector("#generate-report");
const printReportButton = document.querySelector("#print-report");
const reportMessage = document.querySelector("#report-message");
const reportTableWrap = document.querySelector(".report-table-wrap");
const reportTableHead = document.querySelector(".attendance-report-table thead");
const reportTableBody = document.querySelector(".attendance-report-table tbody");
const studentAccountsNav = document.querySelector("#student-accounts-nav");
const validReportStatuses = ["Present", "Late", "Absent", "No Class"];
const reportStatusInitials = { Present: "P", Late: "L", Absent: "A" };

function reportDateString(date) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}

function setReportMessage(message, kind) {
    reportMessage.textContent = message;
    reportMessage.className = `report-message${kind ? ` ${kind}` : ""}`;
    reportMessage.hidden = !message;
}

function clearReportTable() {
    reportTableHead.replaceChildren();
    reportTableBody.replaceChildren();
    reportTableWrap.hidden = true;
    printReportButton.disabled = true;
}

function formatReportDate(dateString) {
    const [, month, day] = dateString.split("-");
    return `${month}/${day}`;
}

function renderAttendanceReport(entries) {
    clearReportTable();
    if (!entries.length) {
        setReportMessage("No saved attendance records were found for this subject and date range.");
        return;
    }

    const dates = [...new Set(entries.map((entry) => entry.attendanceDate))].sort();
    const studentsById = new Map();
    entries.forEach((entry) => {
        if (
            !entry.studentId ||
            !entry.fullName ||
            !/^\d{4}-\d{2}-\d{2}$/.test(entry.attendanceDate) ||
            !validReportStatuses.includes(entry.status)
        ) {
            throw new Error("The attendance report response contains an invalid entry.");
        }
        if (!studentsById.has(entry.studentId)) {
            studentsById.set(entry.studentId, { name: entry.fullName, statuses: new Map() });
        }
        studentsById.get(entry.studentId).statuses.set(entry.attendanceDate, entry.status);
    });

    const headerRow = document.createElement("tr");
    const nameHeading = document.createElement("th");
    nameHeading.scope = "col";
    nameHeading.textContent = "Student Name";
    headerRow.append(nameHeading);
    dates.forEach((date) => {
        const heading = document.createElement("th");
        heading.scope = "col";
        heading.textContent = formatReportDate(date);
        headerRow.append(heading);
    });
    reportTableHead.append(headerRow);
    reportTableWrap.hidden = false;

    studentsById.forEach((student) => {
        const row = document.createElement("tr");
        const nameCell = document.createElement("th");
        nameCell.scope = "row";
        nameCell.textContent = student.name;
        row.append(nameCell);

        dates.forEach((date) => {
            const cell = document.createElement("td");
            const status = student.statuses.get(date);
            if (status) {
                cell.textContent = reportStatusInitials[status] || status;
                cell.className = `report-status ${status.toLowerCase().replace(" ", "-")}`;
                cell.title = status;
                cell.setAttribute("aria-label", status);
            }
            row.append(cell);
        });
        reportTableBody.append(row);
    });

    printReportButton.disabled = false;
    setReportMessage(`${studentsById.size} students · ${dates.length} attendance dates`);
}

async function loadReportSubjects() {
    try {
        const subjects = await window.attendanceAuth.requestJson("/api/admin/attendance/subjects");
        if (!Array.isArray(subjects)) {
            throw new Error("The subject list response was invalid.");
        }
        reportSubject.replaceChildren();
        const placeholder = document.createElement("option");
        placeholder.value = "";
        placeholder.textContent = subjects.length ? "Select a subject" : "No subjects available";
        reportSubject.append(placeholder);

        subjects.forEach((subject) => {
            const option = document.createElement("option");
            option.value = String(subject.subjectId);
            const details = [subject.grade ? `Grade ${subject.grade}` : "", subject.track, subject.section]
                .filter(Boolean);
            option.textContent = details.length
                ? `${subject.subjectName} (${details.join(" · ")})`
                : subject.subjectName;
            reportSubject.append(option);
        });
        if (subjects.length) {
            reportSubject.value = String(subjects[0].subjectId);
            generateReportButton.disabled = false;
            await generateAttendanceReport();
        } else {
            generateReportButton.disabled = true;
            setReportMessage("No subjects are available to report.");
        }
    } catch (error) {
        reportSubject.replaceChildren();
        const option = document.createElement("option");
        option.value = "";
        option.textContent = "Could not load subjects";
        reportSubject.append(option);
        generateReportButton.disabled = true;
        setReportMessage(`Could not load report subjects: ${error.message}`, "error");
    }
}

async function verifyReportPageSession() {
    try {
        const account = await window.attendanceAuth.requestJson("/api/auth/me");
        if (account.authority === "ROLE_STUDENT") {
            window.location.replace("login-student.html");
            return false;
        }
        if (account.mustChangePassword) {
            window.location.replace("admin-account.html");
            return false;
        }
        studentAccountsNav.hidden = account.authority !== "ROLE_MASTER_ADMIN";
        return true;
    } catch (error) {
        window.alert(`Could not verify admin session: ${error.message}`);
        window.location.replace("index.html");
        return false;
    }
}

async function generateAttendanceReport() {
    clearReportTable();
    if (!reportSubject.value || !reportFromDate.value || !reportToDate.value) {
        setReportMessage("Choose a subject and date range to generate the report.", "error");
        return;
    }
    if (reportFromDate.value > reportToDate.value) {
        setReportMessage("The start date must be on or before the end date.", "error");
        return;
    }

    generateReportButton.disabled = true;
    setReportMessage("Loading attendance report...");
    try {
        const params = new URLSearchParams({
            subjectId: reportSubject.value,
            from: reportFromDate.value,
            to: reportToDate.value
        });
        const entries = await window.attendanceAuth.requestJson(
            `/api/admin/attendance/report?${params.toString()}`
        );
        if (!Array.isArray(entries)) {
            throw new Error("The attendance report response was invalid.");
        }
        renderAttendanceReport(entries);
    } catch (error) {
        clearReportTable();
        setReportMessage(`Could not load attendance report: ${error.message}`, "error");
    } finally {
        generateReportButton.disabled = false;
    }
}

const reportToday = new Date();
const reportStartDate = new Date(reportToday);
reportStartDate.setDate(reportStartDate.getDate() - 30);
reportFromDate.value = reportDateString(reportStartDate);
reportToDate.value = reportDateString(reportToday);
generateReportButton.addEventListener("click", generateAttendanceReport);
printReportButton.addEventListener("click", () => {
    document.body.classList.add("printing-report");
    window.print();
});
window.addEventListener("afterprint", () => document.body.classList.remove("printing-report"));

verifyReportPageSession().then((isAuthorized) => {
    if (isAuthorized) {
        loadReportSubjects();
    }
});
