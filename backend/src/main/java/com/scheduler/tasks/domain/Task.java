package com.scheduler.tasks.domain;

public interface Task {

    TaskDefinition definition();

    void execute(TaskContext context) throws TaskExecutionException;
}
