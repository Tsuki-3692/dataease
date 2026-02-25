package io.dataease.permissions.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

import java.io.Serializable;
import java.util.List;

@Data
public class RoleMenuEditor implements Serializable {

    @Schema(description = "角色ID", requiredMode = Schema.RequiredMode.REQUIRED)
    private Long rid;

    @Schema(description = "菜单ID集合")
    private List<Long> menuIds;
}
