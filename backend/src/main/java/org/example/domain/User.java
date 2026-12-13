package org.example.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * 用户。角色不再存在用户表里，而是通过 user_roles 关联（支持一人多角色）。
 * roles / permissions 是查询时填充的展示字段，不落库。
 */
public class User {

    private Integer id;
    private String username;
    private String password;
    private String nickname;
    private boolean enabled = true;
    private List<String> roles;
    private List<String> permissions;

    public User() {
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

    /** 只允许反序列化（注册时传密码），绝不序列化输出 */
    @JsonProperty(access = JsonProperty.Access.WRITE_ONLY)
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

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public List<String> getRoles() {
        return roles;
    }

    public void setRoles(List<String> roles) {
        this.roles = roles;
    }

    public List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(List<String> permissions) {
        this.permissions = permissions;
    }
}
