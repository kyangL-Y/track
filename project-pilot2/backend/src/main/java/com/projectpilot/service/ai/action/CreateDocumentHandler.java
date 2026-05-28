package com.projectpilot.service.ai.action;

import com.projectpilot.dto.DocumentDTO;
import com.projectpilot.entity.KbDocument;
import com.projectpilot.service.KnowledgeService;
import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.service.ai.EntityResolverService;
import com.projectpilot.vo.AiExecutionResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CreateDocumentHandler implements AiActionHandler {

    private final KnowledgeService knowledgeService;
    private final EntityResolverService entityResolver;

    @Override
    public String action() { return "create_document"; }

    @Override
    public AiExecutionResult execute(AiActionContext ctx, Map<String, Object> args) {
        String title = (String) args.get("title");
        if (title == null || title.isBlank()) {
            return AiExecutionResult.needInput("请提供文档标题");
        }

        Long spaceId = null;
        if (args.get("spaceId") != null) {
            spaceId = Long.valueOf(args.get("spaceId").toString());
        } else if (args.get("spaceName") != null) {
            EntityResolverService.ResolveResult r = entityResolver.resolveSpace(args.get("spaceName").toString());
            if (r.getStatus() == EntityResolverService.ResolveStatus.RESOLVED) spaceId = r.getId();
            else if (r.getStatus() == EntityResolverService.ResolveStatus.AMBIGUOUS)
                return AiExecutionResult.needInput("找到多个匹配空间：" + String.join("、", r.getCandidates()));
            else return AiExecutionResult.needInput("未找到空间「" + args.get("spaceName") + "」");
        }
        if (spaceId == null) {
            return AiExecutionResult.needInput("请提供文档所属空间名称或ID");
        }

        DocumentDTO dto = new DocumentDTO();
        dto.setTitle(title);
        dto.setSpaceId(spaceId);
        dto.setContent((String) args.getOrDefault("content", ""));

        KbDocument doc = knowledgeService.createDocument(dto, ctx.getUserId());
        return AiExecutionResult.executed(
                "已创建文档「" + doc.getTitle() + "」",
                "document", doc.getId(),
                List.of(Map.of("type", "navigate", "target", "/knowledge/doc/" + doc.getId()))
        );
    }
}
