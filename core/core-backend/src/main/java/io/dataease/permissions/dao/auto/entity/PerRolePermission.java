package io.dataease.permissions.dao.auto.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;

import java.io.Serializable;

@TableName("per_role_permission")
public class PerRolePermission implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    private Long rid;

    private String permission;

    private String busiFlag;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getRid() {
        return rid;
    }

    public void setRid(Long rid) {
        this.rid = rid;
    }

    public String getPermission() {
        return permission;
    }

    public void setPermission(String permission) {
        this.permission = permission;
    }

    public String getBusiFlag() {
        return busiFlag;
    }

    public void setBusiFlag(String busiFlag) {
        this.busiFlag = busiFlag;
    }

    @Override
    public String toString() {
        return "PerRolePermission{" +
                "id=" + id +
                ", rid=" + rid +
                ", permission='" + permission + '\'' +
                ", busiFlag='" + busiFlag + '\'' +
                '}';
    }
}
