package com.placement.portal.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;

// @Async: emails are sent in the background, so a slow or missing mail server never slows a page down.
// @Scheduled: the daily "deadline closing soon" reminder job.
@Configuration
@EnableAsync
@EnableScheduling
public class AsyncSchedulingConfig {
}
