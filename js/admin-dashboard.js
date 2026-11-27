const validStatuses = ["Present", "Late", "Absent", "No Class"];
const editableStatuses = ["Present", "Late", "Absent"];

const gradeFilter = document.querySelector("#grade-filter");
const sectionFilter = document.querySelector("#section-filter");
const trackFilter = document.querySelector("#track-filter");
const subjectFilter = document.querySelector("#attendance-subject");
const loadButton = document.querySelector("#load-students");
const studentRows = document.querySelector(".student-rows");
const studentCount = document.querySelector(".student-count");
const studentListEyebrow = document.querySelector("#students .eyebrow");
const studentListTitle = document.querySelector("#students h2");
const attendancePrintDate = document.querySelector("#attendance-print-date");
const attendanceMessage = document.querySelector("#attendance-message");
const attendanceChart = document.querySelector(".attendance-chart");
const saveButton = document.querySelector(".save-btn");
const attendanceDateInput = document.querySelector("#attendance-date");
const previousDayButton = document.querySelector("#previous-day");
const nextDayButton = document.querySelector("#next-day");
const noClassButton = document.querySelector("#no-class-button");

let subjects = [];
let students = [];
let selectedDate = getLocalDateString(new Date());
let loadingRoster = false;
let savingAttendance = false;
let rosterRequestSequence = 0;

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

function getSelectedSubject() {
    return subjects.find((subject) => String(subject.subjectId) === subjectFilter.value) || null;
}

function describeSubject(subject) {
    const details = [
        subject.grade ? `Grade ${subject.grade}` : "",
        subject.track || "",
        subject.section ? `Section ${subject.section}` : ""
    ].filter(Boolean);
    return details.length ? `${subject.subjectName} (${details.join(" · ")})` : subject.subjectName;
}

function populateSubjects() {
    subjectFilter.replaceChildren();
    const placeholder = document.createElement("option");
    placeholder.value = "";
    placeholder.textContent = subjects.length ? "Select a subject" : "No subjects available";
    subjectFilter.append(placeholder);

    subjects.forEach((subject) => {
        const option = document.createElement("option");
        option.value = String(subject.subjectId);
        option.textContent = describeSubject(subject);
        subjectFilter.append(option);
    });

    if (subjects.length) {
        subjectFilter.value = String(subjects[0].subjectId);
    }
}

function statusClass(status) {
    return status === "No Class" ? "noclass" : status.toLowerCase();
}

function getFilteredStudents() {
    const selectedTrack = trackFilter.value.trim().toLowerCase();
    const selectedGrade = gradeFilter.value.trim();
    const selectedSection = sectionFilter.value.trim().toUpperCase();

    return students.filter((student) => {
        const matchesTrack = !selectedTrack || student.track.toLowerCase() === selectedTrack;
        const matchesGrade = !selectedGrade || student.grade === selectedGrade;
        const matchesSection = !selectedSection || student.section.toUpperCase() === selectedSection;
        return matchesTrack && matchesGrade && matchesSection;
    });
}

function renderStudentRows(filteredStudents) {
    studentRows.replaceChildren();

    if (filteredStudents.length === 0) {
        const emptyMessage = document.createElement("p");
        emptyMessage.className = "empty-message";
        emptyMessage.textContent = getSelectedSubject()
            ? "No students are enrolled in this subject for the selected date and filters."
            : "Select a subject to view its enrolled students.";
        studentRows.append(emptyMessage);
        return;
    }

    filteredStudents.forEach((student) => {
        const row = document.createElement("div");
        row.className = "student-row";

        const label = document.createElement("label");
        const name = document.createElement("span");
        name.textContent = student.name;
        label.append(name);

        const statusSelect = document.createElement("select");
        statusSelect.className = `status-select ${statusClass(student.status)}`;
        statusSelect.setAttribute("aria-label", `Attendance status for ${student.name}`);

        if (student.status === "No Class") {
            const noClassOption = document.createElement("option");
            noClassOption.value = "No Class";
            noClassOption.textContent = "No Class";
            noClassOption.selected = true;
            statusSelect.append(noClassOption);
        }

        editableStatuses.forEach((statusName) => {
            const option = document.createElement("option");
            option.value = statusName;
            option.textContent = statusName;
            option.selected = student.status === statusName;
            statusSelect.append(option);
        });

        const printStatus = document.createElement("span");
        printStatus.className = "status-print";
        printStatus.textContent = student.status;

        statusSelect.addEventListener("change", () => {
            student.status = statusSelect.value;
            statusSelect.className = `status-select ${statusClass(student.status)}`;
            printStatus.textContent = student.status;
            updateDashboard(false);
        });

        row.append(label, statusSelect, printStatus);
        studentRows.append(row);
    });
}

function updateDashboard(renderRows) {
    const filteredStudents = getFilteredStudents();
    const countedStudents = filteredStudents.filter((student) => student.status !== "No Class");
    const total = countedStudents.length;
    const present = countedStudents.filter((student) => student.status === "Present").length;
    const late = countedStudents.filter((student) => student.status === "Late").length;
    const absent = countedStudents.filter((student) => student.status === "Absent").length;

    document.querySelector("#total-students").textContent = total;
    document.querySelector("#present-count").textContent = present;
    document.querySelector("#late-count").textContent = late;
    document.querySelector("#absent-count").textContent = absent;

    const presentPercent = total ? (present / total) * 100 : 0;
    const latePercent = total ? (late / total) * 100 : 0;
    const absentPercent = total ? (absent / total) * 100 : 0;
    const lateEnd = presentPercent + latePercent;
    const attendanceRate = total ? Math.round(((present + late) / total) * 100) : 0;

    document.querySelector("#chart-present").textContent = `${Math.round(presentPercent)}%`;
    document.querySelector("#chart-late").textContent = `${Math.round(latePercent)}%`;
    document.querySelector("#chart-absent").textContent = `${Math.round(absentPercent)}%`;
    document.querySelector("#attendance-rate").textContent = `${attendanceRate}%`;

    attendanceChart.style.background = total
        ? `conic-gradient(#6860FA 0% ${presentPercent}%, #B669FF ${presentPercent}% ${lateEnd}%, #F445A1 ${lateEnd}% 100%)`
        : "#6c757d";
    attendanceChart.setAttribute(
        "aria-label",
        `Attendance chart: ${Math.round(presentPercent)}% present, ${Math.round(latePercent)}% late, and ${Math.round(absentPercent)}% absent`
    );

    const selectedSubject = getSelectedSubject();
    const trackLabel = trackFilter.value || "All Tracks";
    const gradeLabel = gradeFilter.value ? `Grade ${gradeFilter.value}` : "All Grades";
    const sectionLabel = sectionFilter.value ? `Section ${sectionFilter.value}` : "All Sections";
    studentListEyebrow.textContent = selectedSubject
        ? `${selectedSubject.subjectName} | ${trackLabel} | ${sectionLabel}`
        : "Choose a subject";
    studentListTitle.textContent = `${gradeLabel} Attendance Roster`;
    attendancePrintDate.textContent = selectedDate
        ? `Attendance date: ${new Date(`${selectedDate}T12:00:00`).toLocaleDateString()}`
        : "";
    studentCount.textContent = `${filteredStudents.length} ${filteredStudents.length === 1 ? "Student" : "Students"}`;

    const allStudentsAreNoClass = students.length > 0 &&
        students.every((student) => student.status === "No Class");
    noClassButton.classList.toggle("active", allStudentsAreNoClass);
    noClassButton.textContent = allStudentsAreNoClass
        ? "Cancel No Class"
        : "No Classes / Holiday";
    noClassButton.disabled = loadingRoster || savingAttendance || students.length === 0;
    saveButton.disabled = loadingRoster || savingAttendance || !selectedSubject || students.length === 0;
    loadButton.disabled = loadingRoster || savingAttendance || !selectedSubject;
    subjectFilter.disabled = loadingRoster || savingAttendance || subjects.length === 0;
    attendanceDateInput.disabled = loadingRoster || savingAttendance;
    previousDayButton.disabled = loadingRoster || savingAttendance;
    nextDayButton.disabled = loadingRoster || savingAttendance;

    if (renderRows !== false) {
        renderStudentRows(filteredStudents);
    }
}

async function loadAttendanceForSelectedDate() {
    const selectedSubject = getSelectedSubject();
    const requestSequence = ++rosterRequestSequence;

    if (!selectedSubject) {
        students = [];
        loadingRoster = false;
        setAttendanceMessage(
            subjects.length ? "Select a subject to load attendance." : "No subjects are available. Add a subject before taking attendance.",
            subjects.length ? "" : "error"
        );
        updateDashboard();
        return;
    }

    loadingRoster = true;
    setAttendanceMessage(`Loading ${selectedSubject.subjectName} attendance...`);
    updateDashboard();

    try {
        const roster = await window.attendanceAuth.requestJson(
            `/api/admin/attendance/records?subjectId=${encodeURIComponent(selectedSubject.subjectId)}&date=${encodeURIComponent(selectedDate)}`
        );
        if (requestSequence !== rosterRequestSequence) {
            return;
        }
        if (!Array.isArray(roster)) {
            throw new Error("The attendance roster response was invalid.");
        }

        students = roster.map((entry) => {
            if (!validStatuses.includes(entry.status)) {
                throw new Error(`The attendance status for ${entry.fullName || entry.studentId} is invalid.`);
            }
            return {
                studentId: entry.studentId,
                name: entry.fullName,
                grade: entry.grade || "",
                track: entry.track || "",
                section: entry.section || "",
                status: entry.status
            };
        });
        setAttendanceMessage(
            students.length
                ? `${students.length} enrolled ${students.length === 1 ? "student" : "students"} loaded for ${selectedSubject.subjectName}.`
                : `No active student enrollments for ${selectedSubject.subjectName} on this date.`
        );
    } catch (error) {
        if (requestSequence !== rosterRequestSequence) {
            return;
        }
        students = [];
        setAttendanceMessage(`Could not load attendance: ${error.message}`, "error");
    } finally {
        if (requestSequence === rosterRequestSequence) {
            loadingRoster = false;
            updateDashboard();
        }
    }
}

async function saveAttendanceForSelectedDate() {
    const selectedSubject = getSelectedSubject();
    if (!selectedSubject || students.length === 0 || savingAttendance) {
        return;
    }

    const savedSubjectId = selectedSubject.subjectId;
    const savedDate = selectedDate;
    savingAttendance = true;
    updateDashboard(false);
    setAttendanceMessage(`Saving attendance for ${selectedSubject.subjectName}...`);

    try {
        await window.attendanceAuth.requestJson("/api/admin/attendance/records", {
            method: "PUT",
            body: {
                subjectId: Number(savedSubjectId),
                attendanceDate: savedDate,
                entries: students.map((student) => ({
                    studentId: student.studentId,
                    status: student.status
                }))
            }
        });
        setAttendanceMessage(
            `Attendance saved for ${selectedSubject.subjectName} on ${new Date(`${savedDate}T12:00:00`).toLocaleDateString()}.`,
            "success"
        );
    } catch (error) {
        setAttendanceMessage(`Could not save attendance: ${error.message}`, "error");
    } finally {
        savingAttendance = false;
        updateDashboard(false);
    }
}

async function loadSubjectsAndInitialRoster() {
    attendanceDateInput.value = selectedDate;
    loadButton.disabled = true;
    subjectFilter.disabled = true;
    setAttendanceMessage("Loading subjects...");

    try {
        const response = await window.attendanceAuth.requestJson("/api/admin/attendance/subjects");
        if (!Array.isArray(response)) {
            throw new Error("The subject list response was invalid.");
        }
        subjects = response;
        populateSubjects();
        if (subjects.length === 0) {
            students = [];
            setAttendanceMessage("No subjects are available. Add a subject before taking attendance.", "error");
            updateDashboard();
            return;
        }
        await loadAttendanceForSelectedDate();
    } catch (error) {
        students = [];
        subjectFilter.replaceChildren();
        const option = document.createElement("option");
        option.value = "";
        option.textContent = "Could not load subjects";
        subjectFilter.append(option);
        setAttendanceMessage(`Could not load subjects: ${error.message}`, "error");
        updateDashboard();
    }
}

function changeSelectedDay(numberOfDays) {
    const date = new Date(`${selectedDate}T12:00:00`);
    date.setDate(date.getDate() + numberOfDays);
    selectedDate = getLocalDateString(date);
    attendanceDateInput.value = selectedDate;
    loadAttendanceForSelectedDate();
}

subjectFilter.addEventListener("change", loadAttendanceForSelectedDate);
loadButton.addEventListener("click", loadAttendanceForSelectedDate);
trackFilter.addEventListener("change", () => updateDashboard());
gradeFilter.addEventListener("change", () => updateDashboard());
sectionFilter.addEventListener("change", () => updateDashboard());
attendanceDateInput.addEventListener("change", () => {
    if (!attendanceDateInput.value) {
        attendanceDateInput.value = selectedDate;
        return;
    }
    selectedDate = attendanceDateInput.value;
    loadAttendanceForSelectedDate();
});
previousDayButton.addEventListener("click", () => changeSelectedDay(-1));
nextDayButton.addEventListener("click", () => changeSelectedDay(1));
saveButton.addEventListener("click", saveAttendanceForSelectedDate);
noClassButton.addEventListener("click", async () => {
    const isNoClassDay = students.length > 0 &&
        students.every((student) => student.status === "No Class");
    const newStatus = isNoClassDay ? "Present" : "No Class";
    students.forEach((student) => {
        student.status = newStatus;
    });
    updateDashboard();
    await saveAttendanceForSelectedDate();
});
document.querySelector("#print-attendance").addEventListener("click", () => window.print());

loadSubjectsAndInitialRoster();
