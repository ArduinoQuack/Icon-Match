package dev.dov.iconmatch;

import org.json.*;
import java.io.IOException;

/** Translate the existing vector and quality prompts to Gemini's native JSON API. */
public final class GeminiProtocol {
    public static JSONObject request(JSONObject source) throws Exception {
        JSONArray contents = new JSONArray(), input = source.getJSONArray("input");
        for (int i = 0; i < input.length(); i++) {
            JSONObject message = input.getJSONObject(i);
            JSONArray parts = new JSONArray();
            Object content = message.get("content");
            if (content instanceof String) parts.put(new JSONObject().put("text", content));
            else {
                JSONArray items = (JSONArray) content;
                for (int j = 0; j < items.length(); j++) {
                    JSONObject item = items.getJSONObject(j);
                    if ("input_text".equals(item.getString("type"))) parts.put(new JSONObject().put("text", item.getString("text")));
                    else if ("input_image".equals(item.getString("type"))) {
                        String url = item.getString("image_url"), prefix = "data:image/png;base64,";
                        if (!url.startsWith(prefix)) throw new IOException("Gemini image must be an inline PNG.");
                        parts.put(new JSONObject().put("inlineData", new JSONObject().put("mimeType", "image/png").put("data", url.substring(prefix.length()))));
                    } else throw new IOException("Unsupported Gemini prompt content.");
                }
            }
            contents.put(new JSONObject().put("role", "user").put("parts", parts));
        }
        JSONObject generation = new JSONObject().put("responseMimeType", "application/json")
            .put("responseJsonSchema", source.getJSONObject("text").getJSONObject("format").getJSONObject("schema"))
            .put("maxOutputTokens", Math.max(4096, source.getInt("max_output_tokens")));
        return new JSONObject().put("contents", contents).put("generationConfig", generation);
    }
    public static JSONObject response(JSONObject response) throws Exception {
        JSONObject feedback = response.optJSONObject("promptFeedback");
        if (feedback != null && !feedback.optString("blockReason").isEmpty()) throw new IOException("Gemini blocked this request: " + feedback.optString("blockReason"));
        JSONArray candidates = response.optJSONArray("candidates");
        if (candidates == null || candidates.length() == 0) throw new IOException("Gemini returned no logo.");
        JSONObject candidate = candidates.getJSONObject(0);
        String finish = candidate.optString("finishReason");
        if (!"STOP".equals(finish)) throw new IOException("Gemini did not finish the response (" + finish + ").");
        JSONArray parts = candidate.getJSONObject("content").getJSONArray("parts");
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < parts.length(); i++) {
            JSONObject part = parts.getJSONObject(i);
            if (!part.optBoolean("thought", false)) text.append(part.optString("text", ""));
        }
        if (text.length() == 0) throw new IOException("Gemini returned no JSON result.");
        return new JSONObject(text.toString());
    }
}
