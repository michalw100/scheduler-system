package com.scheduler.tasks;

import com.scheduler.tasks.domain.*;
import com.scheduler.tasks.infrastructure.SpringTaskRegistry;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class SpringTaskRegistryTest {

    private static Task task(String id) {
        TaskDefinition def = TaskDefinition.builder().id(id).displayName(id).parameters(List.of()).build();
        return new Task() {
            @Override public TaskDefinition definition() { return def; }
            @Override public void execute(TaskContext context) { /* no-op */ }
        };
    }

    @Test
    void indexes_tasks_by_id() {
        var registry = new SpringTaskRegistry(List.of(task("A"), task("B")));
        registry.index();

        assertThat(registry.definitions()).extracting(TaskDefinition::id).containsExactly("A", "B");
        assertThat(registry.find("A")).isPresent();
        assertThat(registry.find("C")).isEmpty();
    }

    @Test
    void rejects_duplicate_ids() {
        var registry = new SpringTaskRegistry(List.of(task("X"), task("X")));
        assertThatThrownBy(registry::index)
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Duplicate");
    }
}
