package com.aitestpilot.workbench;

import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import java.io.File;

@Configuration
public class ArtifactResourceConfiguration implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/artifacts/videos/**")
                .addResourceLocations(resolveVideosLocation());
        registry.addResourceHandler("/artifacts/screenshots/**")
                .addResourceLocations(resolveScreenshotsLocation());
    }

    private String resolveVideosLocation() {
        File backendDirectory = new File(System.getProperty("user.dir"));
        File projectRoot = backendDirectory.getParentFile();
        File videosDirectory = new File(projectRoot == null ? backendDirectory : projectRoot, "videos");
        String location = videosDirectory.toURI().toString();
        return location.endsWith("/") ? location : location + "/";
    }

    private String resolveScreenshotsLocation() {
        File backendDirectory = new File(System.getProperty("user.dir"));
        File projectRoot = backendDirectory.getParentFile();
        File screenshotsDirectory = new File(projectRoot == null ? backendDirectory : projectRoot, "screenshots");
        String location = screenshotsDirectory.toURI().toString();
        return location.endsWith("/") ? location : location + "/";
    }
}
