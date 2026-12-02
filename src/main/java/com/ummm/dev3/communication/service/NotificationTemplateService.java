
package com.ummm.dev3.communication.service;

import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class NotificationTemplateService {

    private static final Pattern PLACEHOLDER_PATTERN =
            Pattern.compile("\\{\\{([a-zA-Z0-9_]+)}}");

    /**
     * Loads a template from src/main/resources/templates.
     */
    public String renderTemplate(
            String templateCode,
            Map<String, Object> params) {

        if (templateCode == null || templateCode.isBlank()) {
            throw new IllegalArgumentException(
                    "Template code cannot be empty");
        }

        if (params == null) {
            throw new IllegalArgumentException(
                    "Template parameters cannot be null");
        }

        if (!templateCode.matches(
                "[a-zA-Z0-9_-]+\\.(txt)")) {
            throw new IllegalArgumentException(
                    "Invalid template filename");
        }

        try {
            ClassPathResource resource =
                    new ClassPathResource(
                            "templates/" + templateCode);

            String template = new String(
                    resource.getInputStream().readAllBytes(),
                    StandardCharsets.UTF_8);

            Matcher matcher =
                    PLACEHOLDER_PATTERN.matcher(template);

            StringBuffer rendered = new StringBuffer();

            while (matcher.find()) {
                String placeholder = matcher.group(1);

                if (!params.containsKey(placeholder)
                        || params.get(placeholder) == null) {
                    throw new IllegalArgumentException(
                            "Missing template parameter: "
                                    + placeholder);
                }

                String value =
                        String.valueOf(params.get(placeholder));

                matcher.appendReplacement(
                        rendered,
                        Matcher.quoteReplacement(value));
            }

            matcher.appendTail(rendered);

            return rendered.toString();

        } catch (IOException exception) {
            throw new IllegalArgumentException(
                    "Unable to load notification template: "
                            + templateCode,
                    exception);
        }
    }
}
