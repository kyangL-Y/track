package com.projectpilot.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.projectpilot.common.Result;
import com.projectpilot.entity.*;
import com.projectpilot.mapper.ActivityMapper;
import com.projectpilot.mapper.LeadPipelineMapper;
import com.projectpilot.mapper.LeadStageMapper;
import com.projectpilot.mapper.PersonMapper;
import com.projectpilot.service.LeadService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

/**
 * 线索控制器
 */
@RestController
@RequestMapping("/api/leads")
@RequiredArgsConstructor
@Tag(name = "线索管理", description = "销售线索 CRUD 与阶段流转")
public class LeadController {

    private final LeadService leadService;
    private final PersonMapper personMapper;
    private final LeadPipelineMapper leadPipelineMapper;
    private final LeadStageMapper leadStageMapper;
    private final ActivityMapper activityMapper;

    /**
     * 分页查询线索列表
     */
    @GetMapping
    public Result<?> list(
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "15") Integer perPage,
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Integer status,
            @RequestParam(required = false) Long leadPipelineId,
            @RequestParam(required = false) Long leadStageId,
            @AuthenticationPrincipal UserDetails userDetails
    ) {
        Long userId = getUserId(userDetails);
        Page<Lead> pageParam = new Page<>(page, perPage);
        IPage<Lead> result = leadService.getLeadList(pageParam, search, status, leadPipelineId, leadStageId, userId);

        // Batch fetch related entities to avoid N+1
        List<Lead> leads = result.getRecords();
        Set<Long> personIds = leads.stream().map(Lead::getPersonId).filter(Objects::nonNull).collect(Collectors.toSet());
        Set<Long> stageIds = leads.stream().map(Lead::getLeadStageId).filter(Objects::nonNull).collect(Collectors.toSet());

        Map<Long, Person> personMap = personIds.isEmpty() ? Map.of() :
                personMapper.selectBatchIds(personIds).stream().collect(Collectors.toMap(Person::getId, p -> p));
        Map<Long, LeadStage> stageMap = stageIds.isEmpty() ? Map.of() :
                leadStageMapper.selectBatchIds(stageIds).stream().collect(Collectors.toMap(LeadStage::getId, s -> s));

        List<Map<String, Object>> enriched = leads.stream().map(lead -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", lead.getId());
            m.put("title", lead.getTitle());
            m.put("description", lead.getDescription());
            m.put("leadValue", lead.getLeadValue());
            m.put("status", lead.getStatus());
            m.put("leadStageId", lead.getLeadStageId());
            m.put("leadPipelineId", lead.getLeadPipelineId());
            m.put("personId", lead.getPersonId());
            m.put("createdAt", lead.getCreatedAt());

            Person person = lead.getPersonId() != null ? personMap.get(lead.getPersonId()) : null;
            m.put("person", person != null ? person.getName() : null);

            LeadStage stage = lead.getLeadStageId() != null ? stageMap.get(lead.getLeadStageId()) : null;
            m.put("stage", stage != null ? stage.getName() : null);

            return m;
        }).collect(Collectors.toList());

        Map<String, Object> pageResult = new LinkedHashMap<>();
        pageResult.put("records", enriched);
        pageResult.put("total", result.getTotal());
        pageResult.put("size", result.getSize());
        pageResult.put("current", result.getCurrent());
        pageResult.put("pages", result.getPages());
        return Result.success(pageResult);
    }

    /**
     * 获取线索详情
     */
    @GetMapping("/{id}")
    public Result<?> detail(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Lead lead = leadService.getLeadById(id, userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", lead.getId());
        result.put("title", lead.getTitle());
        result.put("description", lead.getDescription());
        result.put("leadValue", lead.getLeadValue());
        result.put("status", lead.getStatus());
        result.put("lostReason", lead.getLostReason());
        result.put("closedAt", lead.getClosedAt());
        result.put("expectedCloseDate", lead.getExpectedCloseDate());
        result.put("leadPipelineId", lead.getLeadPipelineId());
        result.put("leadStageId", lead.getLeadStageId());
        result.put("leadSourceId", lead.getLeadSourceId());
        result.put("leadTypeId", lead.getLeadTypeId());
        result.put("createdAt", lead.getCreatedAt());
        result.put("updatedAt", lead.getUpdatedAt());

        // Enrich pipeline
        if (lead.getLeadPipelineId() != null) {
            LeadPipeline pipeline = leadPipelineMapper.selectById(lead.getLeadPipelineId());
            if (pipeline != null) {
                Map<String, Object> pipelineMap = new HashMap<>();
                pipelineMap.put("id", pipeline.getId());
                pipelineMap.put("name", pipeline.getName());
                result.put("pipeline", pipelineMap);
            }
        }

        // Enrich stage
        if (lead.getLeadStageId() != null) {
            LeadStage stage = leadStageMapper.selectById(lead.getLeadStageId());
            if (stage != null) {
                Map<String, Object> stageMap = new HashMap<>();
                stageMap.put("id", stage.getId());
                stageMap.put("name", stage.getName());
                stageMap.put("sortOrder", stage.getSortOrder());
                result.put("stage", stageMap);
            }
        }

        // Enrich person
        if (lead.getPersonId() != null) {
            Person person = personMapper.selectById(lead.getPersonId());
            if (person != null) {
                Map<String, Object> personMap = new LinkedHashMap<>();
                personMap.put("id", person.getId());
                personMap.put("name", person.getName());
                personMap.put("jobTitle", person.getJobTitle());
                personMap.put("emails", person.getEmails());
                personMap.put("contactNumbers", person.getContactNumbers());
                personMap.put("organizationId", person.getOrganizationId());
                result.put("person", personMap);
            }
        }

        return Result.success(result);
    }

    /**
     * 创建线索
     */
    @PostMapping
    public Result<Lead> create(
            @RequestBody Lead lead,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(leadService.createLead(lead, userId));
    }

    /**
     * 更新线索
     */
    @PutMapping("/{id}")
    public Result<Lead> update(
            @PathVariable Long id,
            @RequestBody Lead lead,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        return Result.success(leadService.updateLead(id, lead, userId));
    }

    /**
     * 删除线索
     */
    @DeleteMapping("/{id}")
    public Result<Void> delete(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        leadService.deleteLead(id, userId);
        return Result.success();
    }

    /**
     * 批量删除线索
     */
    @DeleteMapping
    public Result<Void> batchDelete(
            @RequestBody List<Long> ids,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        leadService.deleteLeads(ids, userId);
        return Result.success();
    }

    /**
     * 转换线索状态
     */
    @PostMapping("/{id}/convert")
    public Result<Lead> convert(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Integer status = (Integer) params.get("status");
        String lostReason = (String) params.get("lostReason");
        return Result.success(leadService.convertLeadStatus(id, status, lostReason, userId));
    }

    /**
     * 转换为客户
     */
    @PostMapping("/{id}/convert-to-client")
    public Result<Map<String, Object>> convertToClient(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        Client client = leadService.convertLeadToClient(id, userId);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("clientId", client.getId());
        result.put("clientName", client.getName());
        return Result.success(result);
    }

    /**
     * 获取线索活动记录（排除 note 类型）
     */
    @GetMapping("/{id}/activities")
    public Result<?> getActivities(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        leadService.getLeadById(id, userId);
        List<Activity> activities = activityMapper.selectList(
                new LambdaQueryWrapper<Activity>()
                        .eq(Activity::getLeadId, id)
                        .ne(Activity::getType, "note")
                        .orderByDesc(Activity::getCreatedAt)
        );
        return Result.success(activities);
    }

    /**
     * 添加线索活动
     */
    @PostMapping("/{id}/activities")
    public Result<?> addActivity(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        leadService.getLeadById(id, userId);
        Activity activity = new Activity();
        activity.setLeadId(id);
        activity.setType((String) params.get("type"));
        activity.setTitle((String) params.get("title"));
        activity.setComment((String) params.get("comment"));
        activity.setUserId(userId);
        activity.setIsDone(false);
        activityMapper.insert(activity);
        return Result.success(activity);
    }

    /**
     * 获取线索备注（type='note' 的活动）
     */
    @GetMapping("/{id}/notes")
    public Result<?> getNotes(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        leadService.getLeadById(id, userId);
        List<Activity> notes = activityMapper.selectList(
                new LambdaQueryWrapper<Activity>()
                        .eq(Activity::getLeadId, id)
                        .eq(Activity::getType, "note")
                        .orderByDesc(Activity::getCreatedAt)
        );
        return Result.success(notes);
    }

    /**
     * 添加线索备注
     */
    @PostMapping("/{id}/notes")
    public Result<?> addNote(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        leadService.getLeadById(id, userId);
        Activity note = new Activity();
        note.setLeadId(id);
        note.setType("note");
        note.setTitle("备注");
        note.setComment((String) params.get("content"));
        note.setUserId(userId);
        note.setIsDone(false);
        activityMapper.insert(note);
        return Result.success(note);
    }

    /**
     * 获取线索标签
     */
    @GetMapping("/{id}/tags")
    public Result<?> getTags(
            @PathVariable Long id,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        leadService.getLeadById(id, userId);
        List<Map<String, Object>> tags = new ArrayList<>();

        String[] names = {"重点客户", "价格敏感", "技术需求"};
        String[] colors = {"#409EFF", "#E6A23C", "#67C23A"};

        for (int i = 0; i < 3; i++) {
            Map<String, Object> tag = new HashMap<>();
            tag.put("id", (long) (i + 1));
            tag.put("name", names[i]);
            tag.put("color", colors[i]);
            tags.add(tag);
        }

        return Result.success(tags);
    }

    /**
     * 添加线索标签
     */
    @PostMapping("/{id}/tags")
    public Result<?> addTag(
            @PathVariable Long id,
            @RequestBody Map<String, Object> params,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        leadService.getLeadById(id, userId);
        return Result.success(params);
    }

    /**
     * 删除线索标签
     */
    @DeleteMapping("/{id}/tags/{tagId}")
    public Result<?> removeTag(
            @PathVariable Long id,
            @PathVariable Long tagId,
            @AuthenticationPrincipal UserDetails userDetails) {
        Long userId = getUserId(userDetails);
        leadService.getLeadById(id, userId);
        return Result.success();
    }

    private Long getUserId(UserDetails userDetails) {
        if (userDetails instanceof com.projectpilot.security.CustomUserDetails customUserDetails) {
            return customUserDetails.getUserId();
        }
        throw new IllegalStateException("无法获取用户ID");
    }
}
