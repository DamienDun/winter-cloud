package com.winter.cloud.common.mybatis.controller;

import com.winter.cloud.common.core.annotation.WinterPreAuthorize;
import com.winter.cloud.common.core.constant.ApiConstants;
import com.winter.cloud.common.core.dto.IdInput;
import com.winter.cloud.common.core.dto.IdsInput;
import com.winter.cloud.common.core.web.controller.BaseController;
import com.winter.cloud.common.core.web.domain.R;
import com.winter.cloud.common.log.annotation.Log;
import com.winter.cloud.common.log.enums.BusinessType;
import com.winter.cloud.common.mybatis.service.IBaseService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseBody;

import javax.validation.Valid;

/**
 * 默认 Controller：增删改查基础能力
 *
 * @author Damien
 */
public abstract class DefaultController<TService extends IBaseService<Long, TInput, TOutput>,
        TInput, TOutput> extends BaseController {

    public static final String METHOD_GET_MODULE_NAME = "getModuleName";
    public static final String METHOD_GET_CONTROLLER_MODULE = "getControllerModule";

    private final TService service;

    public DefaultController(TService service) {
        this.service = service;
    }

    public TService getService() {
        return service;
    }

    /**
     * 获取接口模块，用于权限字符控制
     */
    public abstract String getControllerModule();

    /**
     * 获取模块名称（操作日志 useServiceModuleName 时使用）
     */
    public String getModuleName() {
        return service.getModuleName();
    }

    @WinterPreAuthorize(hasPermi = ApiConstants.ADD, useControllerModule = true)
    @Log(businessType = BusinessType.INSERT, useServiceModuleName = true)
    @PostMapping(ApiConstants.ADD)
    @ResponseBody
    public R<TOutput> add(@Valid @RequestBody TInput input) {
        return R.ok(service.add(input));
    }

    @WinterPreAuthorize(hasPermi = ApiConstants.UPDATE, useControllerModule = true)
    @Log(businessType = BusinessType.UPDATE, useServiceModuleName = true)
    @PostMapping(ApiConstants.UPDATE)
    @ResponseBody
    public R<TOutput> update(@Valid @RequestBody TInput input) {
        return R.ok(service.update(input));
    }

    @WinterPreAuthorize(hasPermi = ApiConstants.GET, useControllerModule = true)
    @PostMapping(ApiConstants.GET)
    @ResponseBody
    public R<TOutput> get(@Valid @RequestBody IdInput input) {
        return R.ok(service.get(input.getId()));
    }

    @WinterPreAuthorize(hasPermi = ApiConstants.DELETE, useControllerModule = true)
    @Log(businessType = BusinessType.DELETE, useServiceModuleName = true)
    @PostMapping(ApiConstants.DELETE)
    @ResponseBody
    public R<Void> delete(@Valid @RequestBody IdInput input) {
        service.deleteById(input.getId());
        return R.ok();
    }

    @WinterPreAuthorize(hasPermi = ApiConstants.DELETE, useControllerModule = true)
    @Log(businessType = BusinessType.DELETE, useServiceModuleName = true)
    @PostMapping(ApiConstants.BATCHDELETE)
    @ResponseBody
    public R<Void> batchDelete(@Valid @RequestBody IdsInput input) {
        service.batchDelete(input.getIds());
        return R.ok();
    }
}
