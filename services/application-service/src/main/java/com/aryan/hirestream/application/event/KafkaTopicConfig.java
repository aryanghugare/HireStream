package com.aryan.hirestream.application.event;

import com.aryan.hirestream.common.event.ApplicationStatusChangedEvent;
import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

/** Creates the topic on startup if missing (3 partitions so consumers can scale out later). */
@Configuration
class KafkaTopicConfig {

    @Bean
    NewTopic applicationStatusChangedTopic() {
        return TopicBuilder.name(ApplicationStatusChangedEvent.TOPIC).partitions(3).replicas(1).build();
    }
}
