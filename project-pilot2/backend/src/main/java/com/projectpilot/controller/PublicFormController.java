package com.projectpilot.controller;

import com.projectpilot.common.Result;
import com.projectpilot.entity.SmartTableForm;
import com.projectpilot.entity.SmartTableRecord;
import com.projectpilot.service.SmartTableFormService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/public/forms")
@RequiredArgsConstructor
public class PublicFormController {

    private final SmartTableFormService formService;

    @GetMapping("/{token}")
    public Result<SmartTableForm> getForm(@PathVariable String token) {
        SmartTableForm form = formService.getFormByToken(token);
        if (form == null) {
            return Result.error("表单不存在");
        }
        form.setTableId(null);
        return Result.success(form);
    }

    @PostMapping("/{token}/submit")
    public Result<SmartTableRecord> submitForm(@PathVariable String token,
                                                @RequestBody Map<String, Object> data) {
        try {
            SmartTableRecord record = formService.submitForm(token, data);
            return Result.success(record);
        } catch (RuntimeException e) {
            return Result.error(e.getMessage());
        }
    }
}
