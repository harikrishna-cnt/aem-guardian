package com.adobe.aem.guardian.api;

public record JdkVersion(int major, String source, String target) {
    public static JdkVersion of(int major) {
        return new JdkVersion(major, String.valueOf(major), String.valueOf(major));
    }

    public static JdkVersion unknown() {
        return new JdkVersion(11, "11", "11");
    }
}
