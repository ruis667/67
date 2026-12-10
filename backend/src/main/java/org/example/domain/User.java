package org.example.domain;

/**
 * 用户。
 * role 是 RBAC 的角色：CUSTOMER（学生）/ CANTEEN（食堂员工）/ ADMIN（管理员）。
 * 注意：数据库里只存角色，具体权限由 RolePermissions 映射出来（角色 × 权限矩阵）。
 */
public class User {

    private Integer id;
    private String username;
    private String password;
    private String nickname;
    private String role;

    public User() {
    }

    public User(String username, String password, String nickname, String role) {
        this.username = username;
        this.password = password;
        this.nickname = nickname;
        this.role = role;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    /** 只允许反序列化（注册时传密码），绝不允许序列化输出 —— 防止把密文泄露给前端 */
    @com.fasterxml.jackson.annotation.JsonProperty(access = com.fasterxml.jackson.annotation.JsonProperty.Access.WRITE_ONLY)
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getNickname() {
        return nickname;
    }

    public void setNickname(String nickname) {
        this.nickname = nickname;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    @Override
    public String toString() {
        return "User{" + "id=" + id + ", username='" + username + '\'' + ", role='" + role + '\'' + '}';
    }
}
