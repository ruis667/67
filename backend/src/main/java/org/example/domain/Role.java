package org.example.domain;

/** RBAC 角色。权限通过 role_permissions 关联，不再写死在代码里。 */
public class Role {

    private Integer id;
    private String code;
    private String name;
    private String description;
    /** 该角色拥有的权限 code 列表（查询时填充，非表字段） */
    private java.util.List<String> permissions;

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public java.util.List<String> getPermissions() {
        return permissions;
    }

    public void setPermissions(java.util.List<String> permissions) {
        this.permissions = permissions;
    }
}
