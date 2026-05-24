package com.scheduler.tasks.infrastructure;

import com.scheduler.tasks.domain.Task;
import com.scheduler.tasks.domain.TaskDefinition;
import com.scheduler.tasks.domain.TaskRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Component
@RequiredArgsConstructor
@Slf4j
public class SpringTaskRegistry implements TaskRegistry {

    private final List<Task> tasks;
    private final Map<String, Task> byId = new LinkedHashMap<>();

    @PostConstruct
    public void index() {
        for (Task t : tasks) {
            String id = t.definition().id();
            if (byId.containsKey(id)) {
                throw new IllegalStateException("Duplicate task id: " + id);
            }
            byId.put(id, t);
            log.info("Registered task: {} ({} params)", id, t.definition().parameters().size());
        }
    }

    @Override
    public List<TaskDefinition> definitions() {
        return byId.values().stream().map(Task::definition).toList();
    }

    @Override
    public Optional<Task> find(String taskId) {
        return Optional.ofNullable(byId.get(taskId));
    }
}
