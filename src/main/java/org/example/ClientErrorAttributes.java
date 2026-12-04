package org.example;

import org.springframework.boot.web.error.ErrorAttributeOptions;
import org.springframework.boot.web.servlet.error.DefaultErrorAttributes;
import org.springframework.stereotype.Component;
import org.springframework.web.context.request.WebRequest;

import java.util.Map;

/**
 * Shows the reason for 4xx errors (e.g. "Only merchant accounts can manage shops."), which we
 * write ourselves for the user. 5xx messages stay hidden, since they can carry internal details.
 */
@Component
public class ClientErrorAttributes extends DefaultErrorAttributes {

    @Override
    public Map<String, Object> getErrorAttributes(WebRequest request, ErrorAttributeOptions options) {
        Map<String, Object> attributes =
                super.getErrorAttributes(request, options.including(ErrorAttributeOptions.Include.MESSAGE));
        boolean clientError = attributes.get("status") instanceof Integer status && status >= 400 && status < 500;
        if (!clientError && !options.isIncluded(ErrorAttributeOptions.Include.MESSAGE)) {
            attributes.remove("message");
        }
        return attributes;
    }
}
