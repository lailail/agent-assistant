package com.example.agentassistant.infrastructure.tool;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import org.jsoup.Jsoup;
import org.springframework.stereotype.Component;

@Component
public class HttpToolSupport {

    // 这个类把“发 HTTP 请求、解析 JSON、抽正文”这些通用动作集中起来，避免每个工具重复写。
    private final HttpClient httpClient = HttpClient.newHttpClient();
    private final ObjectMapper objectMapper;

    public HttpToolSupport(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public JsonNode getJson(String url) throws IOException, InterruptedException {
        // 适合像搜索接口这类直接返回 JSON 的场景。
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().build();
        String body = httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
        return objectMapper.readTree(body);
    }

    public String fetchText(String url) throws IOException, InterruptedException {
        // 先拿 HTML，再用 Jsoup 抽出可见文本，减少标签噪音。
        HttpRequest request = HttpRequest.newBuilder(URI.create(url)).GET().build();
        String body = httpClient.send(request, HttpResponse.BodyHandlers.ofString()).body();
        return Jsoup.parse(body).text();
    }

    public String encode(String value) {
        // 查询参数必须先 URL 编码，否则空格和特殊字符会导致请求失败。
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
