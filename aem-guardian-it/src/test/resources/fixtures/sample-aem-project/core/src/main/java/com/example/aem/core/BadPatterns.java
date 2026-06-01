package com.example.aem.core;

import com.day.cq.wcm.api.WCMMode;
import javax.jcr.Node;
import org.apache.sling.api.resource.ResourceResolver;

public class BadPatterns {
    public void badMethod(ResourceResolver resolver, String path) throws Exception {
        Node node = resolver.getResource(path).adaptTo(Node.class);
        WCMMode mode = WCMMode.fromRequest(null);
        ResourceResolver admin = resolver.getAdministrativeResourceResolver(null);
    }
}
