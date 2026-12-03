const calendar = document.querySelector(".calendar");
const calendarTitle = document.querySelector("#calendar-title");
const previousMonthButton = document.querySelector("#previous-month");
const nextMonthButton = document.querySelector("#next-month");
const subjectAttendanceSelect = document.querySelector("#subject-attendance-select");
const attendanceMessage = document.querySelector("#student-attendance-message");
const ALL_SUBJECTS = "__all_subjects__";
const today = new Date();
let displayedDate = new Date(today.getFullYear(), today.getMonth(), 1);
let loggedInUser = JSON.parse(sessionStorage.getItem("loggedInUser") || "null");
let attendanceRecords = [];
let selectedSubject = ALL_SUBJECTS;

function getLocalDateString(date) {
    const year = date.getFullYear();
    const month = String(date.getMonth() + 1).padStart(2, "0");
    const day = String(date.getDate()).padStart(2, "0");
    return `${year}-${month}-${day}`;
}

function setAttendanceMessage(message, kind) {
    attendanceMessage.textContent = message;
    attendanceMessage.className = `attendance-message${kind ? ` ${kind}` : ""}`;
    attendanceMessage.hidden = !message;
}

function getSubjectName(entry) {
    return String(entry.subjectName || "").trim() || "Subject";
}

function getRecordsForDate(dateKey) {
    return attendanceRecords.filter((entry) =>
        entry.attendanceDate === dateKey &&
        (selectedSubject === ALL_SUBJECTS || getSubjectName(entry) === selectedSubject)
    );
}

function getStudentStatus(dateKey) {
    const dayEntries = getRecordsForDate(dateKey);
    if (dayEntries.length === 0) {
        return null;
    }

    const statuses = dayEntries.map((entry) => entry.status);
    if (statuses.includes("Absent")) {
        return "Absent";
    }
    if (statuses.includes("Late")) {
        return "Late";
    }
    if (statuses.includes("Present")) {
        return "Present";
    }
    return "No Class";
}

function getAttendanceEntries() {
    return attendanceRecords
        .filter((entry) => ["Present", "Late", "Absent"].includes(entry.status))
        .sort((first, second) => {
            const dateOrder = second.attendanceDate.localeCompare(first.attendanceDate);
            return dateOrder || String(first.subjectName).localeCompare(String(second.subjectName));
        });
}

function getSelectedAttendanceEntries() {
    return getAttendanceEntries().filter((entry) =>
        selectedSubject === ALL_SUBJECTS || getSubjectName(entry) === selectedSubject
    );
}

function populateSubjectSelector() {
    const subjects = [...new Set(getAttendanceEntries().map(getSubjectName))]
        .sort((first, second) => first.localeCompare(second));
    subjectAttendanceSelect.replaceChildren();

    const allSubjectsOption = document.createElement("option");
    allSubjectsOption.value = ALL_SUBJECTS;
    allSubjectsOption.textContent = "All subjects";
    subjectAttendanceSelect.append(allSubjectsOption);

    subjects.forEach((subject) => {
        const option = document.createElement("option");
        option.value = subject;
        option.textContent = subject;
        subjectAttendanceSelect.append(option);
    });

    if (!subjects.includes(selectedSubject)) {
        selectedSubject = ALL_SUBJECTS;
    }
    subjectAttendanceSelect.value = selectedSubject;
    subjectAttendanceSelect.disabled = subjects.length === 0;
}

function renderSubjectAttendance() {
    const entries = getSelectedAttendanceEntries();
    const present = entries.filter((entry) => entry.status === "Present").length;
    const late = entries.filter((entry) => entry.status === "Late").length;
    const absent = entries.filter((entry) => entry.status === "Absent").length;
    const total = entries.length;
    const attendanceRate = total ? Math.round(((present + late) / total) * 100) : 0;

    document.querySelector("#subject-present-count").textContent = present;
    document.querySelector("#subject-late-count").textContent = late;
    document.querySelector("#subject-absent-count").textContent = absent;
    document.querySelector("#subject-attendance-rate").textContent = `${attendanceRate}%`;

    const emptyMessage = document.querySelector("#subject-attendance-empty");
    emptyMessage.textContent = selectedSubject === ALL_SUBJECTS
        ? "No attendance records yet."
        : `No attendance records for ${selectedSubject} yet.`;
    emptyMessage.hidden = total > 0;
}

function getAttendanceClass(dateKey) {
    const status = getStudentStatus(dateKey);
    return status ? status === "No Class" ? "noclass" : status.toLowerCase() : "noclass";
}

function renderCalendar() {
    const year = displayedDate.getFullYear();
    const month = displayedDate.getMonth();
    const firstWeekday = new Date(year, month, 1).getDay();
    const daysInMonth = new Date(year, month + 1, 0).getDate();
    const monthName = displayedDate.toLocaleString("default", { month: "long" });
    const weekdays = ["Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat"];

    calendar.replaceChildren();
    calendarTitle.textContent = `${monthName} ${year}`;

    weekdays.forEach((weekday) => {
        const header = document.createElement("div");
        header.className = "day weekday";
        header.textContent = weekday;
        calendar.append(header);
    });

    for (let index = 0; index < firstWeekday; index++) {
        const blank = document.createElement("div");
        blank.className = "day blank";
        calendar.append(blank);
    }

    for (let day = 1; day <= daysInMonth; day++) {
        const dateKey = getLocalDateString(new Date(year, month, day));
        const dateEntries = getRecordsForDate(dateKey);
        const dateCell = document.createElement("div");
        dateCell.className = `day ${getAttendanceClass(dateKey)}`;
        dateCell.textContent = day;
        dateCell.title = dateEntries.length
            ? dateEntries.map((entry) => `${entry.subjectName}: ${entry.status}`).join("\n")
            : "No record";

        if (year === today.getFullYear() && month === today.getMonth() && day === today.getDate()) {
            dateCell.classList.add("today");
        }
        calendar.append(dateCell);
    }
}

function renderAttendanceSummary() {
    const entries = getAttendanceEntries();
    const present = entries.filter((entry) => entry.status === "Present").length;
    const late = entries.filter((entry) => entry.status === "Late").length;
    const absent = entries.filter((entry) => entry.status === "Absent").length;
    const total = entries.length;
    const attendanceRate = total ? Math.round(((present + late) / total) * 100) : 0;
    const presentPercent = total ? (present / total) * 100 : 0;
    const latePercent = total ? (late / total) * 100 : 0;
    const absentPercent = total ? (absent / total) * 100 : 0;
    const lateEnd = presentPercent + latePercent;

    document.querySelector("#student-attendance-rate").textContent = `${attendanceRate}%`;
    document.querySelector("#student-present-count").textContent = present;
    document.querySelector("#student-late-count").textContent = late;
    document.querySelector("#student-absent-count").textContent = absent;
    document.querySelector("#student-chart-present").textContent = `${Math.round(presentPercent)}%`;
    document.querySelector("#student-chart-late").textContent = `${Math.round(latePercent)}%`;
    document.querySelector("#student-chart-absent").textContent = `${Math.round(absentPercent)}%`;
    const attendanceChart = document.querySelector("#student-attendance-chart");
    attendanceChart.style.background = total
        ? `conic-gradient(#68C3F5 0% ${presentPercent}%, #F7C568 ${presentPercent}% ${lateEnd}%, #EA66A6 ${lateEnd}% 100%)`
        : "#6c757d";
    attendanceChart.setAttribute(
        "aria-label",
        `Attendance breakdown: ${Math.round(presentPercent)}% present, ${Math.round(latePercent)}% late, and ${Math.round(absentPercent)}% absent`
    );

    const absenceAlert = document.querySelector("#absence-alert");
    absenceAlert.hidden = absent < 3;
    if (!absenceAlert.hidden) {
        document.querySelector("#absence-alert-text").textContent =
            `You have ${absent} recorded absences. Please contact your instructor if you need support.`;
    }

    const score = document.querySelector(".health .score");
    const healthStatus = document.querySelector("#attendance-health-status");
    score.textContent = `${attendanceRate}%`;
    if (total === 0) {
        healthStatus.textContent = "No attendance records";
    } else if (attendanceRate >= 90) {
        healthStatus.textContent = "Excellent";
    } else if (attendanceRate >= 75) {
        healthStatus.textContent = "Good";
    } else {
        healthStatus.textContent = "Needs Improvement";
    }

    const historyBody = document.querySelector("#attendance-history-body");
    const historyEntries = getSelectedAttendanceEntries();
    historyBody.replaceChildren();
    historyEntries.slice(0, 10).forEach((entry) => {
        const row = document.createElement("tr");
        const dateCell = document.createElement("td");
        const subjectCell = document.createElement("td");
        const statusCell = document.createElement("td");
        const displayDate = new Date(`${entry.attendanceDate}T12:00:00`);

        dateCell.textContent = displayDate.toLocaleDateString("default", {
            month: "short",
            day: "numeric",
            year: "numeric"
        });
        subjectCell.textContent = entry.subjectName || "Subject";
        statusCell.textContent = entry.status;
        row.append(dateCell, subjectCell, statusCell);
        historyBody.append(row);
    });

    if (historyEntries.length === 0) {
        const emptyRow = document.createElement("tr");
        const emptyCell = document.createElement("td");
        emptyCell.colSpan = 3;
        emptyCell.textContent = "No attendance records";
        emptyRow.append(emptyCell);
        historyBody.append(emptyRow);
    }
}

function renderHeatMap() {
    const heatmap = document.querySelector(".heatmap");
    heatmap.replaceChildren();
    const year = displayedDate.getFullYear();
    const month = displayedDate.getMonth();
    const daysInMonth = new Date(year, month + 1, 0).getDate();

    for (let day = 1; day <= 28; day++) {
        const cell = document.createElement("div");
        cell.className = "box";

        if (day <= daysInMonth) {
            const status = getStudentStatus(getLocalDateString(new Date(year, month, day)));
            if (status === "No Class") {
                cell.classList.add("gray");
            } else if (status) {
                cell.classList.add(status === "Present" ? "green" : status === "Absent" ? "red" : "yellow");
            } else {
                cell.classList.add("gray");
            }
            cell.title = `${day}: ${status || "No record"}`;
        } else {
            cell.classList.add("gray");
        }
        heatmap.append(cell);
    }
}

function renderDashboard() {
    renderCalendar();
    renderAttendanceSummary();
    renderHeatMap();
    renderSubjectAttendance();
}

async function loadAttendanceHistory() {
    setAttendanceMessage("Loading your attendance records...");
    try {
        const response = await window.attendanceAuth.requestJson("/api/student/attendance");
        if (!Array.isArray(response)) {
            throw new Error("The attendance history response was invalid.");
        }
        attendanceRecords = response;
        populateSubjectSelector();
        setAttendanceMessage(
            attendanceRecords.length
                ? `${attendanceRecords.length} subject attendance ${attendanceRecords.length === 1 ? "record" : "records"} loaded.`
                : "No attendance records have been recorded for you yet."
        );
        renderDashboard();
    } catch (error) {
        attendanceRecords = [];
        populateSubjectSelector();
        setAttendanceMessage(`Could not load attendance history: ${error.message}`, "error");
        renderDashboard();
    }
}

if (!loggedInUser || loggedInUser.role !== "student") {
    window.location.replace("login-student.html");
} else {
    window.attendanceAuth.requestJson("/api/auth/me")
        .then(async (account) => {
            if (account.authority !== "ROLE_STUDENT") {
                sessionStorage.removeItem("loggedInUser");
                window.location.replace("login-student.html");
                return;
            }
            if (account.mustChangePassword) {
                window.location.replace("student-account.html");
                return;
            }
            const studentProfile = await window.attendanceAuth.requestJson("/api/student/account");
            const grade = String(studentProfile.grade || "").trim();
            const gradeLabel = /^Grade\s/i.test(grade) ? grade : grade ? `Grade ${grade}` : "";
            const classDetails = [gradeLabel, studentProfile.track, studentProfile.section]
                .map((detail) => String(detail || "").trim())
                .filter(Boolean)
                .join(" ");
            loggedInUser = {
                ...loggedInUser,
                name: account.fullName
            };
            sessionStorage.setItem("loggedInUser", JSON.stringify(loggedInUser));
            const headerTitle = document.querySelector(".header h1");
            const studentClass = document.querySelector("#student-class");
            if (headerTitle) {
                headerTitle.textContent = `Welcome ${loggedInUser.name}`;
            }
            if (studentClass) {
                studentClass.textContent = classDetails || "Class details unavailable";
            }
            await loadAttendanceHistory();
        })
        .catch((error) => {
            sessionStorage.removeItem("loggedInUser");
            window.alert(`Your student session could not be verified: ${error.message}`);
            window.location.replace("login-student.html");
        });
}

previousMonthButton.addEventListener("click", () => {
    displayedDate = new Date(displayedDate.getFullYear(), displayedDate.getMonth() - 1, 1);
    renderDashboard();
});

nextMonthButton.addEventListener("click", () => {
    displayedDate = new Date(displayedDate.getFullYear(), displayedDate.getMonth() + 1, 1);
    renderDashboard();
});

subjectAttendanceSelect.addEventListener("change", () => {
    selectedSubject = subjectAttendanceSelect.value;
    renderDashboard();
});

renderDashboard();
