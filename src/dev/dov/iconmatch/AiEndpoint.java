package dev.dov.iconmatch;

import java.net.URI;

/** Validated provider routing shared by import and manual setup. */
public final class AiEndpoint {
    public final String provider, base;
    public AiEndpoint(String provider, String base) throws Exception {
        String p = provider.trim().toLowerCase(java.util.Locale.ROOT);
        if (p.equals("google")) p = "gemini";
        if (!p.equals("openai") && !p.equals("gemini")) throw new Exception("Choose OpenAI or Gemini as the provider.");
        String b = base.trim().replaceAll("/+$", "");
        URI uri = new URI(b);
        if (!"https".equals(uri.getScheme()) || uri.getHost() == null || uri.getUserInfo() != null || uri.getQuery() != null || uri.getFragment() != null)
            throw new Exception("Use an HTTPS API base URL without credentials in the address.");
        if ("generativelanguage.googleapis.com".equalsIgnoreCase(uri.getHost())) {
            p = "gemini";
            String path = uri.getPath();
            if (path == null || path.isEmpty()) path = "/v1beta";
            if (path.endsWith("/openai")) path = path.substring(0, path.length() - 7);
            if (!path.equals("/v1beta") && !path.equals("/v1")) throw new Exception("Use Google's Gemini API base URL, without a model or method.");
            b = new URI("https", null, uri.getHost(), uri.getPort(), path, null, null).toString();
        }
        this.provider = p; this.base = b;
    }
    public static String model(String value) throws Exception {
        String model = value.trim();
        if (model.startsWith("models/")) model = model.substring(7);
        if (!model.matches("[A-Za-z0-9._-]{1,120}")) throw new Exception("Enter a model ID, such as gemini-2.5-pro or gpt-6.1-sol.");
        return model;
    }
}
