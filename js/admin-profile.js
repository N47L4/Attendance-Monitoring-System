const studentAccountsNav = document.getElementById("student-accounts-nav");
const adminAccountName = document.getElementById("admin-account-name");
const adminAccountAccess = document.getElementById("admin-account-access");
const adminAvatarButton = document.getElementById("admin-avatar-button");
const adminAvatarFile = document.getElementById("admin-avatar-file");
const adminAvatarInitials = document.getElementById("admin-avatar-initials");
const adminAvatarImage = document.getElementById("admin-avatar-image");
const adminAvatarRemove = document.getElementById("admin-avatar-remove");
const adminProfileMessage = document.getElementById("admin-profile-message");

function getAdminInitials(accountName) {
    const nameParts = String(accountName || "Admin").match(/[A-Za-z0-9]+/g) || ["Admin"];
    if (nameParts.length > 1) {
        return `${nameParts[0][0]}${nameParts[nameParts.length - 1][0]}`.toUpperCase();
    }
    return nameParts[0].slice(0, 2).toUpperCase();
}

function getAdminAccessLabel(authority) {
    const labels = {
        ROLE_MASTER_ADMIN: "Master Admin",
        ROLE_ADMISSIONS: "Attendance Admin"
    };
    if (labels[authority]) {
        return labels[authority];
    }
    return String(authority || "Admin")
        .replace(/^ROLE_/, "")
        .toLowerCase()
        .split("_")
        .filter(Boolean)
        .map((part) => part[0].toUpperCase() + part.slice(1))
        .join(" ");
}

function showAdminProfileMessage(message, kind) {
    adminProfileMessage.textContent = message;
    adminProfileMessage.className = `profile-message${kind ? ` ${kind}` : ""}`;
    adminProfileMessage.hidden = !message;
}

function renderAdminAvatar(imageData) {
    const hasImage = Boolean(imageData);
    adminAvatarImage.hidden = !hasImage;
    adminAvatarInitials.hidden = hasImage;
    adminAvatarRemove.hidden = !hasImage;
    if (hasImage) {
        adminAvatarImage.src = `data:image/jpeg;base64,${imageData}`;
    } else {
        adminAvatarImage.removeAttribute("src");
    }
}

function encodeProfilePicture(file) {
    const objectUrl = URL.createObjectURL(file);
    return new Promise((resolve, reject) => {
        const image = new Image();
        image.onload = () => {
            try {
                const maxDimension = 256;
                const scale = Math.min(
                    1,
                    maxDimension / Math.max(image.naturalWidth, image.naturalHeight)
                );
                const width = Math.max(1, Math.round(image.naturalWidth * scale));
                const height = Math.max(1, Math.round(image.naturalHeight * scale));
                const canvas = document.createElement("canvas");
                canvas.width = width;
                canvas.height = height;
                const context = canvas.getContext("2d");
                if (!context) {
                    throw new Error("This browser could not prepare the profile picture.");
                }
                context.fillStyle = "#fff";
                context.fillRect(0, 0, width, height);
                context.drawImage(image, 0, 0, width, height);
                resolve(canvas.toDataURL("image/jpeg", 0.82).split(",")[1]);
            } catch (error) {
                reject(error);
            } finally {
                URL.revokeObjectURL(objectUrl);
            }
        };
        image.onerror = () => {
            URL.revokeObjectURL(objectUrl);
            reject(new Error("The selected file could not be opened as an image."));
        };
        image.src = objectUrl;
    });
}

async function saveAdminProfilePicture(imageData) {
    showAdminProfileMessage("Saving profile picture...", "");
    try {
        const profile = await window.attendanceAuth.requestJson("/api/admin/profile-picture", {
            method: "PUT",
            body: { imageData }
        });
        renderAdminAvatar(profile.imageData);
        showAdminProfileMessage(
            profile.imageData ? "Profile picture saved to your account." : "Profile picture removed.",
            "success"
        );
    } catch (error) {
        showAdminProfileMessage(error.message, "error");
    }
}

window.attendanceAuth.requestJson("/api/auth/me")
    .then((account) => {
        if (account.authority === "ROLE_STUDENT") {
            window.location.replace("login-student.html");
            return;
        }
        if (account.mustChangePassword) {
            window.location.replace("admin-account.html");
            return;
        }
        studentAccountsNav.hidden = account.authority === "ROLE_MASTER_ADMIN" ? false : true;
        const accountName = account.username || "Admin";
        adminAccountName.textContent = accountName;
        adminAccountAccess.textContent = getAdminAccessLabel(account.authority);
        adminAvatarInitials.textContent = getAdminInitials(accountName);
        window.attendanceAuth.requestJson("/api/admin/profile-picture")
            .then((profile) => renderAdminAvatar(profile.imageData))
            .catch((error) => showAdminProfileMessage(error.message, "error"));
    })
    .catch((error) => {
        window.alert(`Could not verify admin session: ${error.message}`);
        window.location.replace("index.html");
    });

adminAvatarButton.addEventListener("click", () => adminAvatarFile.click());
adminAvatarFile.addEventListener("change", async () => {
    const file = adminAvatarFile.files[0];
    if (!file) {
        return;
    }
    if (!["image/jpeg", "image/png", "image/webp"].includes(file.type)) {
        showAdminProfileMessage("Choose a JPEG, PNG, or WebP image.", "error");
        adminAvatarFile.value = "";
        return;
    }
    if (file.size > 5 * 1024 * 1024) {
        showAdminProfileMessage("Choose an image smaller than 5 MB.", "error");
        adminAvatarFile.value = "";
        return;
    }

    adminAvatarButton.disabled = true;
    try {
        const imageData = await encodeProfilePicture(file);
        await saveAdminProfilePicture(imageData);
    } catch (error) {
        showAdminProfileMessage(error.message, "error");
    } finally {
        adminAvatarButton.disabled = false;
        adminAvatarFile.value = "";
    }
});
adminAvatarRemove.addEventListener("click", () => saveAdminProfilePicture(null));
