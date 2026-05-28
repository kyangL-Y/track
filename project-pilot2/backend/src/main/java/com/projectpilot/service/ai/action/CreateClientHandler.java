package com.projectpilot.service.ai.action;

import com.projectpilot.dto.ClientDTO;
import com.projectpilot.entity.Client;
import com.projectpilot.service.ClientService;
import com.projectpilot.service.ai.AiActionContext;
import com.projectpilot.vo.AiExecutionResult;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

@Component
@RequiredArgsConstructor
public class CreateClientHandler implements AiActionHandler {

    private final ClientService clientService;

    @Override
    public String action() { return "create_client"; }

    @Override
    public AiExecutionResult execute(AiActionContext ctx, Map<String, Object> args) {
        String name = (String) args.get("name");
        if (name == null || name.isBlank()) {
            return AiExecutionResult.needInput("请提供客户名称");
        }

        ClientDTO dto = new ClientDTO();
        dto.setName(name);
        dto.setIndustry((String) args.get("industry"));
        dto.setOrganization((String) args.get("organization"));
        dto.setStrategicLevel((String) args.get("strategicLevel"));
        dto.setUserId(ctx.getUserId());

        Client client = clientService.createClient(dto, ctx.getUserId());
        return AiExecutionResult.executed(
                "已创建客户「" + client.getName() + "」",
                "client", client.getId(),
                List.of(Map.of("type", "refresh", "target", "client:list"),
                        Map.of("type", "navigate", "target", "/clients/" + client.getId()))
        );
    }
}
