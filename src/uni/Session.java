package uni;

public final class Session {

    public static String username;
    public static String email;
    public static String role;
    public static String password;
    public static String staffId;
    public static String departmentCode;
    public static String displayName;

    private Session() {
    }

    private static boolean roleIs(String name) {
        return role != null && role.equalsIgnoreCase(name);
    }

    public static boolean isAdmin() {
        return roleIs("admin")
                || (role == null && "admin".equalsIgnoreCase(username))
                || "admin@ums.local".equalsIgnoreCase(email);
    }

    public static boolean isStudent() {
        return roleIs("student");
    }

    public static boolean isLecturer() {
        return roleIs("lecturer");
    }

    public static boolean isHod() {
        return roleIs("hod");
    }

    public static boolean isBursar() {
        return roleIs("bursar");
    }

    public static boolean isTeaching() {
        return isLecturer() || isHod();
    }

    public static boolean isStaff() {
        return isAdmin() || isTeaching() || isBursar();
    }

    public static boolean canManageResults() {
        return isAdmin() || isHod();
    }

    public static String roleLabel() {
        if (isAdmin()) {
            return "Administrator";
        }
        if (isHod()) {
            return "Head of Department";
        }
        if (isLecturer()) {
            return "Lecturer";
        }
        if (isBursar()) {
            return "Bursar";
        }
        if (isStudent()) {
            return "Student";
        }
        return role == null ? "User" : role;
    }

    public static void clear() {
        username = null;
        email = null;
        role = null;
        password = null;
        staffId = null;
        departmentCode = null;
        displayName = null;
    }
}
