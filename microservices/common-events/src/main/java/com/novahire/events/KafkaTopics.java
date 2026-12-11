package com.novahire.events;

public final class KafkaTopics {
    private KafkaTopics() {}

    public static final String JOB_CREATED = "job-created";
    public static final String APPLICATION_SUBMITTED = "application-submitted";
    public static final String APPLICATION_STATUS_UPDATED = "application-status-updated";
    public static final String RESUME_UPLOADED = "resume-uploaded";
}
