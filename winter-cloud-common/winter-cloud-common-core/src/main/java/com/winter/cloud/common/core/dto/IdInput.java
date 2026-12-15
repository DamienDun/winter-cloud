package com.winter.cloud.common.core.dto;

import lombok.Getter;
import lombok.Setter;

import javax.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * id 入参
 *
 * @author Damien
 */
@Getter
@Setter
public class IdInput implements Serializable {

    private static final long serialVersionUID = 5857956409070863601L;

    /** 主键 id */
    @NotNull(message = "id不能为空")
    private Long id;

    public IdInput() {
    }

    public IdInput(Long id) {
        this.id = id;
    }
}
