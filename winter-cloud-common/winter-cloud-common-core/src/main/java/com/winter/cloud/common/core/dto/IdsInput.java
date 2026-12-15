package com.winter.cloud.common.core.dto;

import com.winter.cloud.common.core.annotation.valid.NotEmptyCollection;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.util.List;

/**
 * id 列表入参
 *
 * @author Damien
 */
@Getter
@Setter
public class IdsInput implements Serializable {

    private static final long serialVersionUID = -4794284915934584004L;

    /** id 列表 */
    @NotEmptyCollection(message = "id列表不能为空")
    private List<Long> ids;

    public IdsInput() {
    }

    public IdsInput(List<Long> ids) {
        this.ids = ids;
    }
}
