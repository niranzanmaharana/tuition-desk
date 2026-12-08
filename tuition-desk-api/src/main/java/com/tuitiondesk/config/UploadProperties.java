package com.tuitiondesk.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Getter
@Setter
@Component
@ConfigurationProperties(prefix = "app.upload")
public class UploadProperties {

    /** Root folder under the project for uploaded files (relative or absolute). */
    private String dir = "uploads";

    /** Public URL prefix mapped to {@link #dir}. */
    private String publicPath = "/uploads";
}
