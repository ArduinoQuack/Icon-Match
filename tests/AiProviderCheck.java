package dev.dov.iconmatch;

import org.json.*;

public final class AiProviderCheck {
    static void check(boolean ok) { if (!ok) throw new AssertionError(); }
    static void rejected(Throwing action) throws Exception { try { action.run(); } catch (Exception expected) { return; } throw new AssertionError("Expected rejection"); }
    interface Throwing { void run() throws Exception; }
    public static void main(String[] args) throws Exception {
        for (String base : new String[]{"https://generativelanguage.googleapis.com/v1beta", "https://generativelanguage.googleapis.com/v1beta/openai/"}) {
            AiEndpoint endpoint = new AiEndpoint("openai", base);
            check(endpoint.provider.equals("gemini"));
            check(endpoint.base.equals("https://generativelanguage.googleapis.com/v1beta"));
        }
        check(new AiEndpoint("gemini", "https://generativelanguage.googleapis.com").base.endsWith("/v1beta"));
        check(new AiEndpoint("openai", "https://example.com/v1/").provider.equals("openai"));
        check(AiEndpoint.model(" models/gemini-2.5-pro ").equals("gemini-2.5-pro"));
        rejected(() -> AiEndpoint.model(""));
        rejected(() -> AiEndpoint.model("x?key=secret"));
        rejected(() -> new AiEndpoint("openai", "http://example.com/v1"));
        rejected(() -> new AiEndpoint("openai", "https://user:secret@example.com/v1"));
        rejected(() -> new AiEndpoint("openai", "https://example.com/v1?key=secret"));
        rejected(() -> new AiEndpoint("gemini", "https://generativelanguage.googleapis.com/v1beta/models/x"));
        JSONObject schema = new JSONObject("{\"type\":\"object\",\"properties\":{\"ready\":{\"type\":\"boolean\"}},\"required\":[\"ready\"]}");
        JSONObject source = new JSONObject().put("model", "gemini-2.5-pro").put("max_output_tokens",8192)
            .put("text",new JSONObject().put("format",new JSONObject().put("schema",schema)))
            .put("input",new JSONArray().put(new JSONObject().put("content",new JSONArray()
                .put(new JSONObject().put("type","input_text").put("text","draw logo"))
                .put(new JSONObject().put("type","input_image").put("image_url","data:image/png;base64,YWJj")))));
        JSONObject result=GeminiProtocol.request(source);
        JSONArray parts=result.getJSONArray("contents").getJSONObject(0).getJSONArray("parts");
        check(parts.getJSONObject(0).getString("text").equals("draw logo"));
        check(parts.getJSONObject(1).getJSONObject("inlineData").getString("data").equals("YWJj"));
        check(result.getJSONObject("generationConfig").getJSONObject("responseJsonSchema").toString().equals(schema.toString()));
        check(!result.has("model") && !result.has("reasoning") && !result.has("store"));
        source.put("input",new JSONArray().put(new JSONObject().put("content","Return ready true.")));
        check(GeminiProtocol.request(source).getJSONArray("contents").getJSONObject(0).getJSONArray("parts").getJSONObject(0).getString("text").equals("Return ready true."));
        JSONObject reply=new JSONObject("{\"candidates\":[{\"finishReason\":\"STOP\",\"content\":{\"parts\":[{\"thought\":true,\"text\":\"ignore this\"},{\"text\":\"{\\\"ready\\\":\"},{\"text\":\"true}\"}]}}]}");
        check(GeminiProtocol.response(reply).getBoolean("ready"));
        reply.getJSONArray("candidates").getJSONObject(0).put("finishReason","MAX_TOKENS");
        rejected(() -> GeminiProtocol.response(reply));
        rejected(() -> GeminiProtocol.response(new JSONObject("{\"promptFeedback\":{\"blockReason\":\"SAFETY\"}}")));
        rejected(() -> GeminiProtocol.response(new JSONObject("{\"candidates\":[]}")));
        if(args.length>0)java.nio.file.Files.write(java.nio.file.Paths.get(args[0]),GeminiProtocol.request(source).toString().getBytes("UTF-8"));
        System.out.println("Provider routing, Gemini multimodal/schema conversion, and error checks passed");
    }
}
