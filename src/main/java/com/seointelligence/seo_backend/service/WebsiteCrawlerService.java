package com.seointelligence.seo_backend.service;

import com.seointelligence.seo_backend.dto.ScanResponse;
import org.springframework.transaction.annotation.Transactional;
import com.seointelligence.seo_backend.entity.CrawledPage;
import com.seointelligence.seo_backend.entity.User;
import com.seointelligence.seo_backend.entity.WebsiteScan;
import com.seointelligence.seo_backend.repository.CrawledPageRepository;
import com.seointelligence.seo_backend.repository.ScanRepository;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.parser.Parser;
import org.jsoup.select.Elements;

import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import java.time.Duration;
import java.time.LocalDateTime;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Queue;
import java.util.Set;

@Service
public class WebsiteCrawlerService {

    private static final int MAX_BODY_BYTES = 2 * 1024 * 1024;
    private static final int MAX_REDIRECTS = 5;

    private final UrlSecurityValidator urlValidator;
    private final ScanRepository scanRepository;
    private final CrawledPageRepository pageRepository;

    private final HttpClient httpClient;

    public WebsiteCrawlerService(
            UrlSecurityValidator urlValidator,
            ScanRepository scanRepository,
            CrawledPageRepository pageRepository
    ) {

        this.urlValidator = urlValidator;
        this.scanRepository = scanRepository;
        this.pageRepository = pageRepository;

        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8))
                .followRedirects(HttpClient.Redirect.NEVER)
                .version(HttpClient.Version.HTTP_1_1)
                .build();
    }
    @Transactional(readOnly = true)
    public ScanResponse getScanResponse(WebsiteScan scan) {

        WebsiteScan completeScan = scanRepository
                .findByIdAndUserId(scan.getId(), scan.getUser().getId())
                .orElseThrow(() ->
                        new IllegalArgumentException("Scan not found")
                );

        return ScanResponse.from(completeScan);
    }

    @Transactional(readOnly = true)
    public List<ScanResponse> getMyScans(Long userId) {

        return scanRepository.findByUserIdOrderByStartedAtDesc(userId)
                .stream()
                .map(ScanResponse::from)
                .toList();
    }

    public WebsiteScan startScan(
            String inputUrl,
            Integer requestedMaxPages,
            User user
    ) {

        URI startUri = urlValidator.validate(normalizeInput(inputUrl));

        int maxPages = requestedMaxPages == null
                ? 10
                : Math.min(requestedMaxPages, 20);

        WebsiteScan scan = new WebsiteScan(
                startUri.toString(),
                user
        );

        scan = scanRepository.save(scan);

        try {

            Queue<URI> queue = new ArrayDeque<>();
            Set<String> discovered = new HashSet<>();
            List<CrawledPage> crawledPages = new ArrayList<>();

            queue.add(startUri);
            discovered.add(pageKey(startUri));

            // Discover sitemap pages first.
            discoverSitemap(startUri, queue, discovered, maxPages);

            while (!queue.isEmpty() &&
                    crawledPages.size() < maxPages) {

                URI currentUri = queue.poll();

                try {

                    FetchResult result = fetch(currentUri);

                    if (result.statusCode() != 200) {
                        continue;
                    }

                    String contentType = result.contentType();

                    if (contentType == null ||
                            !contentType.toLowerCase(Locale.ROOT)
                                    .contains("text/html")) {
                        continue;
                    }

                    Document document = Jsoup.parse(
                            result.body(),
                            result.finalUri().toString()
                    );

                    CrawledPage page = extractPage(
                            document,
                            result.finalUri(),
                            result.statusCode()
                    );

                    page.setScan(scan);
                    crawledPages.add(page);

                    discoverLinks(
                            document,
                            result.finalUri(),
                            queue,
                            discovered,
                            maxPages
                    );

                } catch (Exception pageError) {
                    // A single failed page should not stop the whole crawl.
                    System.err.println(
                            "Page crawl failed: " + currentUri
                    );
                }
            }

            pageRepository.saveAll(crawledPages);

            scan.setTotalPages(crawledPages.size());
            scan.setStatus(
                    crawledPages.isEmpty()
                            ? "FAILED"
                            : "COMPLETED"
            );

            if (crawledPages.isEmpty()) {
                scan.setErrorMessage(
                        "No crawlable HTML pages were found."
                );
            }

        } catch (Exception exception) {

            scan.setStatus("FAILED");
            scan.setErrorMessage(
                    safeErrorMessage(exception)
            );

        }

        scan.setCompletedAt(LocalDateTime.now());

        return scanRepository.save(scan);
    }

    private String normalizeInput(String input) {

        String value = input.trim();

        if (!value.matches("(?i)^https?://.*")) {
            value = "https://" + value;
        }

        return value;
    }

    private FetchResult fetch(URI initialUri) throws Exception {

        URI currentUri = initialUri;

        for (int redirect = 0; redirect <= MAX_REDIRECTS; redirect++) {

            // Revalidate every URL, including redirect destinations.
            currentUri = urlValidator.validate(currentUri.toString());

            HttpRequest request = HttpRequest.newBuilder()
                    .uri(currentUri)
                    .timeout(Duration.ofSeconds(15))
                    .header(
                            "User-Agent",
                            "SEOIntelligenceBot/1.0"
                    )
                    .header(
                            "Accept",
                            "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.5"
                    )
                    .GET()
                    .build();

            HttpResponse<InputStream> response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofInputStream()
            );

            int status = response.statusCode();

            if (isRedirect(status)) {

                try (InputStream ignored = response.body()) {
                    // Close the redirect response body.
                }

                String location = response.headers()
                        .firstValue("Location")
                        .orElseThrow(() ->
                                new IllegalArgumentException(
                                        "Redirect has no destination"
                                )
                        );

                if (redirect == MAX_REDIRECTS) {
                    throw new IllegalArgumentException(
                            "Too many redirects"
                    );
                }

                currentUri = currentUri.resolve(location);
                continue;
            }

            String contentType = response.headers()
                    .firstValue("Content-Type")
                    .orElse("");

            try (InputStream input = response.body()) {

                byte[] body = readLimited(input, MAX_BODY_BYTES);

                return new FetchResult(
                        currentUri,
                        status,
                        contentType,
                        body
                );
            }
        }

        throw new IllegalArgumentException("Redirect limit exceeded");
    }

    private boolean isRedirect(int status) {

        return status == 301
                || status == 302
                || status == 303
                || status == 307
                || status == 308;
    }

    private byte[] readLimited(
            InputStream input,
            int maxBytes
    ) throws Exception {

        ByteArrayOutputStream output = new ByteArrayOutputStream();

        byte[] buffer = new byte[8192];

        int total = 0;
        int count;

        while ((count = input.read(buffer)) != -1) {

            total += count;

            if (total > maxBytes) {
                throw new IllegalArgumentException(
                        "Website response is too large"
                );
            }

            output.write(buffer, 0, count);
        }

        return output.toByteArray();
    }

    private CrawledPage extractPage(
            Document document,
            URI pageUri,
            int statusCode
    ) {

        CrawledPage page = new CrawledPage();

        page.setUrl(pageUri.toString());
        page.setStatusCode(statusCode);

        page.setTitle(
                document.title().isBlank()
                        ? null
                        : document.title()
        );

        Element description = document.selectFirst(
                "meta[name=description]"
        );

        page.setMetaDescription(
                description == null
                        ? null
                        : description.attr("content")
        );

        page.setH1Count(document.select("h1").size());

        page.setInternalLinks(
                countLinks(document, pageUri, true)
        );

        page.setExternalLinks(
                countLinks(document, pageUri, false)
        );

        Element canonical = document.selectFirst(
                "link[rel=canonical]"
        );

        page.setCanonicalUrl(
                canonical == null
                        ? null
                        : pageUri.resolve(
                        canonical.attr("href")
                ).toString()
        );

        String text = document.body() == null
                ? ""
                : document.body().text();

        page.setWordCount(
                text.isBlank()
                        ? 0
                        : text.trim().split("\\s+").length
        );

        page.setFetchedAt(LocalDateTime.now());

        return page;
    }

    private int countLinks(
            Document document,
            URI currentUri,
            boolean internal
    ) {

        int count = 0;

        for (Element link : document.select("a[href]")) {

            try {

                URI linkUri = currentUri.resolve(
                        link.attr("href")
                );

                if (!isHttp(linkUri)) {
                    continue;
                }

                boolean sameOrigin = sameOrigin(
                        currentUri,
                        linkUri
                );

                if (internal == sameOrigin) {
                    count++;
                }

            } catch (Exception ignored) {
                // Ignore invalid links.
            }
        }

        return count;
    }

    private void discoverLinks(
            Document document,
            URI currentUri,
            Queue<URI> queue,
            Set<String> discovered,
            int maxPages
    ) {

        for (Element link : document.select("a[href]")) {

            if (discovered.size() >= maxPages * 5) {
                break;
            }

            try {

                URI linkUri = currentUri.resolve(
                        link.attr("href")
                );

                linkUri = cleanPageUri(linkUri);

                if (!isHttp(linkUri)) {
                    continue;
                }

                if (!sameOrigin(currentUri, linkUri)) {
                    continue;
                }

                String key = pageKey(linkUri);

                if (discovered.add(key)) {
                    queue.add(linkUri);
                }

            } catch (Exception ignored) {
                // Ignore invalid or unsupported links.
            }
        }
    }

    private void discoverSitemap(
            URI startUri,
            Queue<URI> queue,
            Set<String> discovered,
            int maxPages
    ) {

        URI sitemapUri = startUri.resolve("/sitemap.xml");

        try {

            FetchResult result = fetch(sitemapUri);

            if (result.statusCode() != 200) {
                return;
            }

            String type = result.contentType().toLowerCase(Locale.ROOT);

            if (!type.contains("xml") && !type.contains("text/plain")) {
                return;
            }

            Document xml = Jsoup.parse(
                    new String(result.body(), java.nio.charset.StandardCharsets.UTF_8),
                    sitemapUri.toString(),
                    Parser.xmlParser()
            );

            Elements locations = xml.select("url > loc");

            // Keep the initial implementation simple: ignore nested sitemap indexes.
            for (Element location : locations) {

                if (discovered.size() >= maxPages * 5) {
                    break;
                }

                try {

                    URI pageUri = cleanPageUri(
                            URI.create(location.text().trim())
                    );

                    if (sameOrigin(startUri, pageUri)) {

                        String key = pageKey(pageUri);

                        if (discovered.add(key)) {
                            queue.add(pageUri);
                        }
                    }

                } catch (Exception ignored) {
                    // Ignore malformed sitemap entries.
                }
            }

        } catch (Exception exception) {
            System.out.println("Sitemap unavailable; using internal links.");
        }
    }

    private URI cleanPageUri(URI uri) throws Exception {

        return new URI(
                uri.getScheme(),
                uri.getAuthority(),
                uri.getPath(),
                uri.getQuery(),
                null
        ).normalize();
    }

    private boolean isHttp(URI uri) {

        return uri.getScheme() != null
                && (
                uri.getScheme().equalsIgnoreCase("http")
                        || uri.getScheme().equalsIgnoreCase("https")
        )
                && uri.getHost() != null;
    }

    private boolean sameOrigin(URI first, URI second) {

        return first.getScheme().equalsIgnoreCase(second.getScheme())
                && first.getHost().equalsIgnoreCase(second.getHost())
                && effectivePort(first) == effectivePort(second);
    }

    private int effectivePort(URI uri) {

        if (uri.getPort() != -1) {
            return uri.getPort();
        }

        return uri.getScheme().equalsIgnoreCase("https")
                ? 443
                : 80;
    }

    private String pageKey(URI uri) {

        String path = uri.getPath() == null
                ? "/"
                : uri.getPath();

        String query = uri.getQuery() == null
                ? ""
                : "?" + uri.getQuery();

        return uri.getScheme().toLowerCase(Locale.ROOT)
                + "://"
                + uri.getAuthority().toLowerCase(Locale.ROOT)
                + path
                + query;
    }

    private String safeErrorMessage(Exception exception) {

        String message = exception.getMessage();

        if (message == null || message.isBlank()) {
            return "Website scan failed.";
        }

        return message.length() > 500
                ? message.substring(0, 500)
                : message;
    }

    private record FetchResult(
            URI finalUri,
            int statusCode,
            String contentType,
            byte[] body
    ) {
    }
}