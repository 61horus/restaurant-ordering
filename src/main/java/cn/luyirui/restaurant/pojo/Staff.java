package cn.luyirui.restaurant.pojo;

/**
 * 员工账号。对应表 STAFF(staff_id, username, password_hash, display_name, role_name)。
 *
 * <p>本期只用来登录，不做按钮级权限——角色列留着，但代码里不据此分流。
 */
public class Staff {

    private Integer staffId;
    private String username;
    private String passwordHash;
    private String displayName;
    private String roleName;

    public Integer getStaffId() {
        return staffId;
    }

    public void setStaffId(Integer staffId) {
        this.staffId = staffId;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    @Override
    public String toString() {
        return "Staff{staffId=" + staffId + ", username='" + username + "', displayName='" + displayName + "'}";
    }
}
