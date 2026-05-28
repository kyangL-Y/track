package com.projectpilot.service.ai;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.projectpilot.entity.Client;
import com.projectpilot.entity.KbSpace;
import com.projectpilot.entity.Project;
import com.projectpilot.entity.User;
import com.projectpilot.mapper.ClientMapper;
import com.projectpilot.mapper.KbSpaceMapper;
import com.projectpilot.mapper.ProjectMapper;
import com.projectpilot.mapper.UserMapper;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class EntityResolverService {

    private final UserMapper userMapper;
    private final ProjectMapper projectMapper;
    private final KbSpaceMapper kbSpaceMapper;
    private final ClientMapper clientMapper;

    public enum ResolveStatus { RESOLVED, AMBIGUOUS, NOT_FOUND }

    @Data
    public static class ResolveResult {
        private ResolveStatus status;
        private Long id;
        private List<String> candidates;

        public static ResolveResult resolved(Long id) {
            ResolveResult r = new ResolveResult();
            r.setStatus(ResolveStatus.RESOLVED);
            r.setId(id);
            return r;
        }

        public static ResolveResult ambiguous(List<String> candidates) {
            ResolveResult r = new ResolveResult();
            r.setStatus(ResolveStatus.AMBIGUOUS);
            r.setCandidates(candidates);
            return r;
        }

        public static ResolveResult notFound() {
            ResolveResult r = new ResolveResult();
            r.setStatus(ResolveStatus.NOT_FOUND);
            return r;
        }
    }
    public ResolveResult resolveUser(String name) {
        if (name == null || name.isBlank()) return ResolveResult.notFound();
        List<User> users = userMapper.selectList(new LambdaQueryWrapper<User>()
                .like(User::getNickname, name).or().like(User::getUsername, name)
                .last("LIMIT 5"));
        if (users.isEmpty()) return ResolveResult.notFound();
        if (users.size() == 1) return ResolveResult.resolved(users.get(0).getId());
        return ResolveResult.ambiguous(users.stream()
                .map(u -> u.getNickname() != null ? u.getNickname() : u.getUsername())
                .collect(Collectors.toList()));
    }

    public ResolveResult resolveProject(String name) {
        if (name == null || name.isBlank()) return ResolveResult.notFound();
        List<Project> projects = projectMapper.selectList(new LambdaQueryWrapper<Project>()
                .like(Project::getName, name).last("LIMIT 5"));
        if (projects.isEmpty()) return ResolveResult.notFound();
        if (projects.size() == 1) return ResolveResult.resolved(projects.get(0).getId());
        return ResolveResult.ambiguous(projects.stream()
                .map(Project::getName).collect(Collectors.toList()));
    }

    public ResolveResult resolveSpace(String name) {
        if (name == null || name.isBlank()) return ResolveResult.notFound();
        List<KbSpace> spaces = kbSpaceMapper.selectList(new LambdaQueryWrapper<KbSpace>()
                .like(KbSpace::getName, name).last("LIMIT 5"));
        if (spaces.isEmpty()) return ResolveResult.notFound();
        if (spaces.size() == 1) return ResolveResult.resolved(spaces.get(0).getId());
        return ResolveResult.ambiguous(spaces.stream()
                .map(KbSpace::getName).collect(Collectors.toList()));
    }

    public ResolveResult resolveClient(String name) {
        if (name == null || name.isBlank()) return ResolveResult.notFound();
        List<Client> clients = clientMapper.selectList(new LambdaQueryWrapper<Client>()
                .like(Client::getName, name).last("LIMIT 5"));
        if (clients.isEmpty()) return ResolveResult.notFound();
        if (clients.size() == 1) return ResolveResult.resolved(clients.get(0).getId());
        return ResolveResult.ambiguous(clients.stream()
                .map(Client::getName).collect(Collectors.toList()));
    }
}
